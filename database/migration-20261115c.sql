-- 2026-11-15 AI 实景封面迁移
-- 给文章 15-25（原本无实拍图的文章）设置 AI 生成的主题实景封面。
-- 前置条件：frontend/public/images/ai-covers/art-15.jpg ~ art-25.jpg 已随构建发布。
USE conghua_rice;

UPDATE article SET cover_image = '/images/ai-covers/art-15.jpg' WHERE id = 15;
UPDATE article SET cover_image = '/images/ai-covers/art-16.jpg' WHERE id = 16;
UPDATE article SET cover_image = '/images/ai-covers/art-17.jpg' WHERE id = 17;
UPDATE article SET cover_image = '/images/ai-covers/art-18.jpg' WHERE id = 18;
UPDATE article SET cover_image = '/images/ai-covers/art-19.jpg' WHERE id = 19;
UPDATE article SET cover_image = '/images/ai-covers/art-20.jpg' WHERE id = 20;
UPDATE article SET cover_image = '/images/ai-covers/art-21.jpg' WHERE id = 21;
UPDATE article SET cover_image = '/images/ai-covers/art-22.jpg' WHERE id = 22;
UPDATE article SET cover_image = '/images/ai-covers/art-23.jpg' WHERE id = 23;
UPDATE article SET cover_image = '/images/ai-covers/art-24.jpg' WHERE id = 24;
UPDATE article SET cover_image = '/images/ai-covers/art-25.jpg' WHERE id = 25;
