package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.conghua.rice.client.AiImageClient;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.entity.AiGenerationLog;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.ArticleCategory;
import com.conghua.rice.mapper.AiGenerationLogMapper;
import com.conghua.rice.mapper.ArticleCategoryMapper;
import com.conghua.rice.mapper.ArticleMapper;
import com.conghua.rice.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * 文章封面生成服务，两条路径：
 * ① 智能封面（零 token 消耗）：按标题散列 + 分类配色，程序化绘制水墨田园风 SVG，
 *    确定性可复现、离线可用，适合批量为存量文章补齐封面；
 * ② AI 生图（真模型，约 0.14 元/张）：本地模板拼装生图提示词（wanx 服务端 prompt_extend 扩写），
 *    调 DashScope wanx 出图并转存本地，记录 ai_generation_log（type=3）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoverArtService {

    private final ArticleMapper articleMapper;
    private final ArticleCategoryMapper categoryMapper;
    private final AiImageClient aiImageClient;
    private final AiGenerationLogMapper aiGenerationLogMapper;

    @Value("${app.upload-dir}")
    private String uploadDir;

    /* ================= 智能封面（SVG，零消耗） ================= */

    /** 为单篇文章生成智能封面并落库 cover_image，返回相对路径 */
    public String assignSmartCover(Article a) {
        String relative = generateSmartCoverFor(a.getTitle(), a.getCategoryId());
        a.setCoverImage("/uploads/" + relative);
        articleMapper.updateById(a);
        return relative;
    }

    /** 按标题+分类直接生成智能封面文件（供投稿审核自动配封面等场景），返回相对路径 */
    public String generateSmartCoverFor(String title, Long categoryId) {
        Article probe = new Article();
        probe.setId(System.currentTimeMillis() % 100000);
        probe.setTitle(title);
        probe.setCategoryId(categoryId);
        return writeCover("svg", renderSvg(probe).getBytes(StandardCharsets.UTF_8));
    }

    /** 批量为没有封面的文章补齐智能封面，返回补齐数量 */
    public int backfillSmart() {
        List<Article> missing = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .and(w -> w.isNull(Article::getCoverImage).or().eq(Article::getCoverImage, ""))
                .select(Article::getId, Article::getTitle, Article::getSummary,
                        Article::getCategoryId, Article::getCoverImage));
        int count = 0;
        for (Article a : missing) {
            try {
                assignSmartCover(a);
                count++;
            } catch (Exception e) {
                log.error("文章 {} 智能封面生成失败", a.getId(), e);
            }
        }
        return count;
    }

    /* ================= AI 生图（真模型） ================= */

    /** AI 生图封面：本地模板构造提示词（wanx 服务端 prompt_extend 自动扩写）→ wanx 出图 → 转存 uploads + 记生成日志 */
    @Transactional(rollbackFor = Exception.class)
    public String assignAiCover(Article a) {
        String prompt = buildImagePrompt(a);
        String url = aiImageClient.generate(prompt, "1024*576");
        byte[] bytes = download(url);
        String relative = writeCover("png", bytes);

        a.setCoverImage("/uploads/" + relative);
        articleMapper.updateById(a);

        // 记录生成日志（type=3 封面生图），供管理端审计与安全筛查
        AiGenerationLog gen = new AiGenerationLog();
        gen.setType(3);
        gen.setInputParams("{\"articleId\":" + a.getId() + ",\"prompt\":\""
                + prompt.replace("\\", "\\\\").replace("\"", "\\\"") + "\"}");
        gen.setOutputContent("/uploads/" + relative);
        gen.setAdoptStatus(1);
        gen.setSafetyStatus(1);
        gen.setOperatorId(UserContext.getUserId());
        aiGenerationLogMapper.insert(gen);
        return relative;
    }

    /**
     * 本地模板构造生图提示词：标题 + 分类场景词 + 统一黑金水墨风格尾缀。
     * 不调用 chat 模型（账户 chat 额度欠费且省 token），画面相关性由 wanx 的
     * prompt_extend=true 在服务端自动扩写补足。
     */
    private String buildImagePrompt(Article a) {
        String category = categoryName(a.getCategoryId());
        String scene = switch (category == null ? "" : category) {
            case "品种特征" -> "金黄稻穗特写与谷粒纹理";
            case "产区环境" -> "云雾缭绕的山间梯田与溪流村落";
            case "选购方法" -> "米缸、量斗与晶莹大米的静物";
            case "烹饪方法" -> "灶火陶锅米饭升腾的热气";
            case "品牌介绍" -> "稻田日出与丰收仓储的意象";
            default -> "田园稻作场景";
        };
        return "以「" + a.getTitle() + "」为主题的插画：" + scene
                + "，水墨晕染，晨雾留白，黑金色调，东方极简美学，纪录片海报质感，横幅构图";
    }

    private byte[] download(String url) {
        try {
            return new RestTemplateHolder().restTemplate.getForObject(url, byte[].class);
        } catch (Exception e) {
            log.error("下载生成图片失败：{}", url, e);
            throw new BusinessException(503, "生成图片下载失败，请重试");
        }
    }

    /** 单独持有短超时的下载器，避免依赖全局 120s 读超时的 RestTemplate（无超时会无限挂起占用线程） */
    private static class RestTemplateHolder {
        final org.springframework.web.client.RestTemplate restTemplate = build();

        private static org.springframework.web.client.RestTemplate build() {
            org.springframework.http.client.SimpleClientHttpRequestFactory factory =
                    new org.springframework.http.client.SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(5000);
            factory.setReadTimeout(30000);
            return new org.springframework.web.client.RestTemplate(factory);
        }
    }

    /* ================= SVG 绘制 ================= */

    /** 按分类定义的五套黑金配色（底色上→下、主金、三层梯田色） */
    private static final String[][] PALETTES = {
            {"#182418", "#2c3b22", "#d8b45a", "#33462a", "#4a6036", "#667e45"}, // 1 品种特征 墨绿
            {"#121c26", "#20303f", "#e0c274", "#27394a", "#3a5165", "#556e83"}, // 2 产区环境 黛蓝
            {"#221a10", "#392b19", "#d9b768", "#3b2f1c", "#584627", "#7a6236"}, // 3 选购方法 赭石
            {"#251511", "#3d2318", "#dcb266", "#402519", "#5f3a25", "#825536"}, // 4 烹饪方法 暖褐
            {"#151514", "#292723", "#d4b45e", "#2e2c26", "#454237", "#5f5b4a"}  // 5 品牌介绍 玄黑
    };

    private String renderSvg(Article a) {
        String[] pal = palette(a.getCategoryId(), a.getTitle());
        long seed = a.getId() * 31 + a.getTitle().hashCode();
        java.util.Random rnd = new java.util.Random(seed);

        int W = 1600, H = 900;
        int sunX = 1050 + rnd.nextInt(320);          // 太阳横向位置 1050~1370
        int sunY = 190 + rnd.nextInt(140);           // 太阳纵向 190~330
        StringBuilder sb = new StringBuilder(4096);

        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(W)
                .append("\" height=\"").append(H).append("\" viewBox=\"0 0 ").append(W).append(' ').append(H).append("\">");
        sb.append("<defs>")
                .append("<linearGradient id=\"bg\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">")
                .append("<stop offset=\"0\" stop-color=\"").append(pal[0]).append("\"/>")
                .append("<stop offset=\"1\" stop-color=\"").append(pal[1]).append("\"/></linearGradient>")
                .append("<radialGradient id=\"halo\" cx=\"0.5\" cy=\"0.5\" r=\"0.5\">")
                .append("<stop offset=\"0.45\" stop-color=\"").append(pal[2]).append("\" stop-opacity=\"0.55\"/>")
                .append("<stop offset=\"1\" stop-color=\"").append(pal[2]).append("\" stop-opacity=\"0\"/></radialGradient>")
                .append("<filter id=\"soft\" x=\"-40%\" y=\"-40%\" width=\"180%\" height=\"180%\">")
                .append("<feGaussianBlur stdDeviation=\"26\"/></filter>")
                .append("<filter id=\"tsh\" x=\"-20%\" y=\"-20%\" width=\"140%\" height=\"140%\">")
                .append("<feDropShadow dx=\"0\" dy=\"3\" stdDeviation=\"6\" flood-color=\"#000\" flood-opacity=\"0.85\"/></filter>")
                .append("</defs>");

        // 底色 + 太阳（光晕 + 实心盘）
        sb.append("<rect width=\"").append(W).append("\" height=\"").append(H).append("\" fill=\"url(#bg)\"/>");
        sb.append("<circle cx=\"").append(sunX).append("\" cy=\"").append(sunY).append("\" r=\"230\" fill=\"url(#halo)\"/>");
        sb.append("<circle cx=\"").append(sunX).append("\" cy=\"").append(sunY).append("\" r=\"92\" fill=\"")
                .append(pal[2]).append("\" opacity=\"0.92\"/>");

        // 雾带（横向柔光椭圆）
        for (int i = 0; i < 3; i++) {
            int my = 300 + i * 90 + rnd.nextInt(40);
            sb.append("<ellipse cx=\"").append(400 + rnd.nextInt(700)).append("\" cy=\"").append(my)
                    .append("\" rx=\"").append(320 + rnd.nextInt(220)).append("\" ry=\"26\" fill=\"")
                    .append(pal[2]).append("\" opacity=\"0.06\" filter=\"url(#soft)\"/>");
        }

        // 梯田：四层贝塞尔波带，顶层边缘描金
        int[] bandY = {560, 650, 740, 830};
        for (int i = 0; i < bandY.length; i++) {
            int y = bandY[i] + rnd.nextInt(24) - 12;
            int amp = 26 + rnd.nextInt(26);
            sb.append("<path d=\"M0,").append(y)
                    .append(" C").append(300).append(",").append(y - amp)
                    .append(" ").append(520).append(",").append(y + amp)
                    .append(" ").append(800).append(",").append(y)
                    .append(" S").append(1350).append(",").append(y - amp)
                    .append(" ").append(W).append(",").append(y + 8)
                    .append(" L").append(W).append(",").append(H).append(" L0,").append(H).append(" Z\" fill=\"")
                    .append(pal[3 + Math.min(i, 2)]).append("\"/>");
            if (i < 3) {
                sb.append("<path d=\"M0,").append(y)
                        .append(" C").append(300).append(",").append(y - amp)
                        .append(" ").append(520).append(",").append(y + amp)
                        .append(" ").append(800).append(",").append(y)
                        .append(" S").append(1350).append(",").append(y - amp)
                        .append(" ").append(W).append(",").append(y + 8)
                        .append("\" fill=\"none\" stroke=\"").append(pal[2])
                        .append("\" stroke-opacity=\"0.5\" stroke-width=\"2.5\"/>");
            }
        }

        // 散落稻谷（金色小椭圆，随机旋转）
        sb.append("<g fill=\"").append(pal[2]).append("\">");
        for (int i = 0; i < 14; i++) {
            int gx = 120 + rnd.nextInt(950), gy = 120 + rnd.nextInt(380);
            double rot = rnd.nextInt(180);
            sb.append("<ellipse cx=\"").append(gx).append("\" cy=\"").append(gy)
                    .append("\" rx=\"7\" ry=\"3\" opacity=\"").append(0.14 + rnd.nextInt(20) / 100.0)
                    .append("\" transform=\"rotate(").append(rot).append(' ').append(gx).append(' ').append(gy).append(")\"/>");
        }
        sb.append("</g>");

        // 竖排标题（右侧，自上而下、列从右往左），serif 字族
        appendVerticalTitle(sb, a.getTitle(), W);

        // 印章：红底分类印
        String cat = categoryName(a.getCategoryId());
        String sealText = cat == null ? "稻" : cat;
        sb.append("<g transform=\"translate(88,704)\">")
                .append("<rect width=\"96\" height=\"96\" rx=\"10\" fill=\"#9e2b22\" opacity=\"0.92\"/>");
        if (sealText.length() <= 2) {
            sb.append("<text x=\"48\" y=\"").append(sealText.length() == 1 ? 64 : 62)
                    .append("\" text-anchor=\"middle\" font-family=\"serif\" font-size=\"")
                    .append(sealText.length() == 1 ? 46 : 38).append("\" fill=\"#f2e7cd\">")
                    .append(esc(sealText)).append("</text>");
        } else {
            // 4 字分类：两列竖排
            sb.append("<text x=\"32\" y=\"46\" text-anchor=\"middle\" font-family=\"serif\" font-size=\"30\" fill=\"#f2e7cd\">")
                    .append(esc(sealText.substring(0, 2))).append("</text>")
                    .append("<text x=\"32\" y=\"82\" text-anchor=\"middle\" font-family=\"serif\" font-size=\"30\" fill=\"#f2e7cd\">")
                    .append(esc(sealText.substring(2))).append("</text>");
        }
        sb.append("</g>");

        // 底部铭牌线
        sb.append("<line x1=\"88\" y1=\"828\" x2=\"430\" y2=\"828\" stroke=\"").append(pal[2])
                .append("\" stroke-opacity=\"0.55\" stroke-width=\"1.5\"/>");
        sb.append("<text x=\"88\" y=\"866\" font-family=\"serif\" font-size=\"25\" letter-spacing=\"7\" fill=\"")
                .append(pal[2]).append("\" fill-opacity=\"0.8\">从化香米 · 田野档案</text>");
        sb.append("</svg>");
        return sb.toString();
    }

    /** 竖排标题：数字转汉字、剔除竖排不利标点，每列最多 8 字，最多 3 列（超出省略） */
    private void appendVerticalTitle(StringBuilder sb, String title, int W) {
        String t = title.replaceAll("\\s+", "");
        StringBuilder cleaned = new StringBuilder();
        for (char ch : t.toCharArray()) {
            if (ch >= '0' && ch <= '9') {
                cleaned.append("〇一二三四五六七八九".charAt(ch - '0'));
            } else if (ch >= 0x4E00 && ch <= 0x9FA5) {   // 仅保留汉字，竖排下标点/字母渲染易错位
                cleaned.append(ch);
            } else if ((ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z')) {
                cleaned.append(ch);
            }
        }
        t = cleaned.toString();
        if (t.isEmpty()) {
            t = "从化香米";
        }
        int maxCols = 3, perCol = 8, maxChars = maxCols * perCol;
        if (t.length() > maxChars) {
            t = t.substring(0, maxChars - 1) + "…";
        }
        int x = W - 150;
        sb.append("<g font-family=\"'Noto Serif SC','Songti SC',SimSun,serif\" fill=\"#f0e6c8\" filter=\"url(#tsh)\">");
        for (int c = 0; c * perCol < t.length(); c++) {
            String part = t.substring(c * perCol, Math.min(t.length(), (c + 1) * perCol));
            int fontSize = part.length() <= 4 ? 64 : part.length() <= 6 ? 58 : 48;
            int startY = 110;
            sb.append("<text x=\"").append(x - c * (fontSize + 16))
                    .append("\" y=\"").append(startY)
                    .append("\" writing-mode=\"tb\" glyph-orientation-vertical=\"0\" style=\"writing-mode:vertical-rl\"")
                    .append(" font-size=\"").append(fontSize)
                    .append("\" letter-spacing=\"10\">")
                    .append(esc(part)).append("</text>");
        }
        sb.append("</g>");
    }

    private String[] palette(Long categoryId, String title) {
        if (categoryId != null && categoryId >= 1 && categoryId <= PALETTES.length) {
            return PALETTES[(int) (categoryId - 1)];
        }
        int idx = Math.floorMod(title.hashCode(), PALETTES.length);
        return PALETTES[idx];
    }

    private String categoryName(Long id) {
        if (id == null) return null;
        ArticleCategory c = categoryMapper.selectById(id);
        return c == null ? null : c.getName();
    }

    /** 写入 uploads/cover/yyyyMM/，返回相对路径 */
    private String writeCover(String ext, byte[] bytes) {
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        File dir = new File(new File(uploadDir).getAbsoluteFile(), "cover" + File.separator + month);
        dir.mkdirs();
        String name = (ext.equals("svg") ? "smart-" : "ai-")
                + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "." + ext;
        try {
            Files.write(new File(dir, name).toPath(), bytes);
        } catch (Exception e) {
            log.error("封面文件写入失败", e);
            throw new BusinessException(500, "封面文件保存失败");
        }
        return "cover/" + month + "/" + name;
    }

    private String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
