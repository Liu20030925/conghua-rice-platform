<template>
  <div class="home ink-scroll">
    <Teleport to="body">
      <IntroScene v-if="showIntro" @done="onIntroDone" />
    </Teleport>
    <aside ref="railEl" class="chapter-rail mono" :class="{ 'on-ink': railOnInk }" aria-label="章节导航">
      <span class="rail-mark">卷</span>
      <nav>
        <a v-for="chapter in chapters" :key="chapter.id" :href="`#${chapter.id}`"
          :class="{ active: activeChapter === chapter.id, ink: railInkItems[chapter.id] }"
          @click.prevent="scrollToChapter(chapter.id)">
          <b>{{ chapter.no }}</b><span>{{ chapter.label }}</span>
        </a>
      </nav>
      <span class="rail-coordinate">23.4°N</span>
    </aside>

    <!-- ================= 卷首 ================= -->
    <section class="hero" aria-labelledby="hero-title">
      <!-- 开场动画重播：钉在卷首右上角的印章式按钮，刻度盘反向双旋 + 朱砂弧 -->
      <button class="intro-replay" type="button" @click="replayIntro" aria-label="重播开场动画" title="重播开场动画">
        <span class="ir-dial" aria-hidden="true">
          <svg class="ir-ring ir-ticks" viewBox="0 0 48 48">
            <circle cx="24" cy="24" r="21" />
          </svg>
          <svg class="ir-ring ir-arcs" viewBox="0 0 48 48">
            <circle cx="24" cy="24" r="21" />
          </svg>
          <span class="ir-glyph">↻</span>
        </span>
        <span class="ir-label">
          <b class="font-callig">重播开场</b>
          <i class="mono">REPLAY INTRO</i>
        </span>
      </button>

      <div class="hero-scroll">
        <span class="scroll-axis axis-top" aria-hidden="true"></span>
        <span class="scroll-axis axis-bottom" aria-hidden="true"></span>

        <div class="hero-copy">
          <div class="hero-kicker hero-enter enter-1 mono">
            <span>稻 · 光 · 计 划</span>
            <i class="kicker-rule" aria-hidden="true"></i>
            <span>INK SCROLL / 卷 一</span>
            <i class="live-dot" aria-hidden="true"></i>
          </div>

          <h1 id="hero-title" class="hero-title hero-enter enter-2 font-callig">
            <span class="title-line line-one">一米，</span>
            <span class="title-line line-two">一世界。</span>
          </h1>

          <div class="hero-intro hero-enter enter-3">
            <p>在北回归线上，读取一粒米的一百二十天。<br>关于水土、农时，也关于一碗饭为何值得认真对待。</p>
            <div class="hero-actions">
              <button class="pulse-button" type="button" @click="scrollToArticles">
                展卷入田 <span aria-hidden="true">↘</span>
              </button>
              <router-link class="ghost-link" to="/map">
                去看田埂 <span aria-hidden="true">→</span>
              </router-link>
            </div>
          </div>

          <div class="hero-coordinate hero-enter enter-4 mono">
            <span><b><span class="coord-num" data-to="23">23</span>°<span class="coord-num" data-to="26">26</span>′</b>北回归线穿境</span>
            <span><b><span class="coord-num" data-to="120">120</span></b>天，从秧苗到新米</span>
            <span><b>壹</b>本期田野观察</span>
          </div>
        </div>

        <figure class="hero-media hero-enter enter-2">
          <figure class="media-mount shape-torn">
            <img src="/images/banner-dawn.jpg" alt="晨雾中的从化稻田，金色稻穗顺着山麓铺展" fetchpriority="high">
            <HeroField />
            <span class="media-wash" aria-hidden="true"></span>
            <span class="media-ink" aria-hidden="true"></span>
            <figcaption class="mono">
              <span>画心 · 田野封面</span>
              <span>流溪河上游 / 晚造稻田</span>
            </figcaption>
          </figure>
          <span class="hero-seal font-callig" aria-hidden="true">稻香</span>
          <span class="hero-folio mono" aria-hidden="true">二〇二六 · 秋</span>
        </figure>
      </div>
    </section>

    <div class="signal-strip" tabindex="0" aria-label="平台主题：一粒米的来处，一方水土的答案，从田间到餐桌，北回归线23.4度，晚造新米，稻作周期120天">
      <div class="ticker-track">
        <span v-for="n in 2" :key="n" class="ticker-segment mono">
          一粒米的来处 <i>◆</i> 一方水土的答案 <i>◆</i> 从田间到餐桌 <i>◆</i> 北回归线 23.4°N <i>◆</i> 晚造新米登场 <i>◆</i> 稻作周期 120 天 <i>◆</i>&nbsp;
        </span>
      </div>
    </div>

    <!-- ================= 01 风土 ================= -->
    <section id="terroir" class="manifesto section-shell" aria-labelledby="manifesto-title">
      <div class="chapter-grid">
        <header class="chapter-head" v-gather="{ dir: 'left', fx: 'fly' }">
          <span class="chapter-index mono">01</span>
          <span class="chapter-label mono">TERROIR / 风土</span>
          <span class="chapter-note">不是风景明信片，是正在发生的农耕生活。</span>
          <span class="chapter-vert font-callig" aria-hidden="true">水土有灵</span>

          <!-- 卷脊：章节栏从标题一路空到段尾，这里挂一条纵向边注，把这段留白做成可读的产地常数 -->
          <aside class="chapter-spine" aria-label="产地常数">
            <p class="spine-kicker mono">产地常数 / SITE DATA</p>
            <ul class="spine-list">
              <li><b>60—320</b><span>稻田海拔 · m</span></li>
              <li><b>21.6</b><span>年均气温 · ℃</span></li>
              <li><b>1,800</b><span>年降水量 · mm</span></li>
              <li><b>340</b><span>无霜期 · 天</span></li>
              <li><b>水稻土</b><span>主土类 · 冲积土次之</span></li>
            </ul>
            <p class="spine-foot mono">常年参考值，只作读图背景，不作农事依据。</p>
            <span class="spine-seal font-callig" aria-hidden="true">水土</span>
          </aside>
        </header>

        <div class="chapter-body">
          <!-- 一屏排版：左「题与文」右「今日稻事」，四录小注压成通栏一条，
               图组收到最下 —— 三段落各占一行，左栏不再空出半屏 -->
          <div class="manifesto-grid">
            <div class="manifesto-left">
              <h2 id="manifesto-title" class="font-callig" v-gather="{ dir: 'left', fx: 'wipe' }">别把稻田，<br>只当成<span>风景。</span></h2>
              <p class="lead-paragraph" v-gather="{ dir: 'up', fx: 'fly', delay: 100 }">一条河从山里来，一季稻向阳光生长。我们记录那些常被略过的细节：水层深浅、稻花开放时间，以及农人弯下腰时看见了什么。</p>
              <p v-gather="{ dir: 'up', fx: 'fly', delay: 140 }">这里没有悬浮的“田园牧歌”。只有泥土、节气、经验，和一粒米从种子走到餐桌的真实路径。</p>
              <router-link class="ink-link" to="/articles" v-gather="{ dir: 'up', fx: 'fly', delay: 180 }">读从化香米的风土档案 <span aria-hidden="true">↗</span></router-link>
            </div>
            <aside class="field-note" aria-label="今日稻事" v-gather="{ dir: 'right', fx: 'fly', delay: 120 }">
              <div class="field-note-head mono">
                <span>今日稻事 / DAILY NOTE</span>
                <time>{{ rice.date || '十一月 · 晚造' }}</time>
              </div>
              <h3>{{ rice.title }}</h3>
              <p>{{ rice.advice || rice.excerpt }}</p>
              <div class="season-brief">
                <div class="season-row">
                  <span class="season-name">{{ term.current.name }}</span>
                  <span class="season-note">{{ term.current.note }}</span>
                </div>
                <p class="season-next mono">
                  距「{{ term.next.name }}」还有 <b>{{ term.daysToNext }}</b> 天 · 节气日期按常年估算
                </p>
                <div class="season-acts">
                  <router-link :to="{ path: '/search', query: { q: term.current.name } }">
                    查「{{ term.current.name }}」的档案 <span aria-hidden="true">→</span>
                  </router-link>
                  <router-link to="/quiz">按节气练一轮 <span aria-hidden="true">→</span></router-link>
                </div>
              </div>
              <router-link to="/qa">带着问题去问稻香 <span aria-hidden="true">→</span></router-link>
            </aside>
          </div>

          <!-- 四录：水、土、时、米，通栏一条，接住文字与图组之间的空档 -->
          <ul class="terroir-notes" v-gather="{ dir: 'up', fx: 'fly', delay: 180 }">
            <li><b class="font-callig">水</b><span>流溪河上游，山塘与水库引水灌溉，水源清洁、水温适宜。</span></li>
            <li><b class="font-callig">土</b><span>水稻土与冲积土为主，土层深厚，有机质含量较高。</span></li>
            <li><b class="font-callig">时</b><span>一造约一百二十天，从浸种催芽到新米入仓。</span></li>
            <li><b class="font-callig">米</b><span>垩白更少，米质更优。</span></li>
          </ul>

          <div class="origin-collage">
            <figure class="origin-main shape-fan sh-tilt-a" v-gather="{ dir: 'up', fx: 'zoom' }">
              <img src="/images/aerial-river.jpg" alt="航拍视角下，流溪河蜿蜒穿过从化的田块" loading="lazy">
              <figcaption class="mono"><span>画 一</span> 水不是背景，是稻作的起点。<em>流溪河上游</em></figcaption>
            </figure>
            <figure class="origin-side shape-fan sh-tilt-b" v-gather="{ dir: 'down', fx: 'flip', delay: 100 }">
              <img src="/images/ducks-field.jpg" alt="鸭子穿行在绿色稻田间，参与稻鸭共作" loading="lazy">
              <figcaption class="mono"><span>画 二</span> 稻田里，还有一支“除虫鸭卫队”。</figcaption>
            </figure>
            <figure class="origin-corner shape-stone sh-tilt-c" v-gather="{ dir: 'left', fx: 'rotate', delay: 160 }">
              <img src="/images/rice-flower.jpg" alt="正在开放的稻花近景" loading="lazy">
              <figcaption class="mono"><span>画 三</span> 稻花近景 · 田野细节</figcaption>
            </figure>
            <figure class="origin-slip shape-tear-h" v-gather="{ dir: 'up', fx: 'fly', delay: 220 }">
              <img src="/images/grain-macro.jpg" alt="双手捧着洁白饱满的新米" loading="lazy">
              <figcaption class="mono"><span>画 四</span> 稻穗灌浆 · 田里的细节</figcaption>
            </figure>
            <div class="origin-stamp" aria-hidden="true">风土<br>实录<br><b>2026</b></div>
          </div>
          <p class="origin-index mono" v-gather="{ dir: 'up', fx: 'fly', delay: 260 }">
            <span>图版顺序</span>一 · 流溪河上游　二 · 稻鸭共作　三 · 稻花近景　四 · 稻穗灌浆
            <em>四帧皆摄于从化田间</em>
          </p>
        </div>
      </div>
    </section>

    <!-- ================= 02 生长（浓墨一段） ================= -->
    <section id="growth" class="growth" aria-labelledby="growth-title">
      <span class="growth-ridge" aria-hidden="true"></span>
      <div class="section-shell">
        <div class="chapter-grid">
          <header class="chapter-head" v-gather="{ dir: 'up', fx: 'fly' }">
            <span class="chapter-index mono">02</span>
            <span class="chapter-label mono">GROWING SEASON / 生长</span>
            <span class="chapter-note">点击农时，翻动一粒米的一生。</span>
            <span class="chapter-vert font-callig" aria-hidden="true">四时有序</span>

            <!-- 卷脊：把这一造的日期排成竖列，与右侧「DAY 计数」互为经纬 -->
            <aside class="chapter-spine" aria-label="本造农事日历">
              <p class="spine-kicker mono">本造日历 / FIELD LOG</p>
              <ul class="spine-list">
                <li><b class="mono">08.06</b><span>浸种催芽，秧田落谷</span></li>
                <li><b class="mono">08.24</b><span>移栽下田，浅水返青</span></li>
                <li><b class="mono">10.08</b><span>抽穗扬花，保水护穗</span></li>
                <li><b class="mono">11.12</b><span>八成黄时，排水晒田</span></li>
                <li><b class="mono">11.20</b><span>抢晴收割，低温烘干</span></li>
              </ul>
              <p class="spine-foot mono">日期取常年值，实际前后浮动一周上下。</p>
              <span class="spine-seal font-callig" aria-hidden="true">四时</span>
            </aside>
          </header>

          <div class="chapter-body">
            <div class="growth-heading" v-gather="{ dir: 'left', fx: 'wipe' }">
              <h2 id="growth-title" class="font-callig">120 天，<br>时间有了香气。</h2>
              <p>稻谷不赶时间。从秧苗到新米，每一次低头、抽穗与转黄，都有自己的节律。</p>
            </div>

            <div class="stage-tabs mono" role="tablist" aria-label="稻作生长阶段" @keydown.left.prevent="stepStage(-1)" @keydown.right.prevent="stepStage(1)">
              <button v-for="(stage, index) in stages" :key="stage.name" type="button" role="tab"
                :id="`stage-tab-${index}`" :aria-selected="activeStage === index"
                :aria-controls="`stage-panel-${index}`" :tabindex="activeStage === index ? 0 : -1"
                :class="{ active: activeStage === index }" @click="activeStage = index">
                <span>{{ String(index + 1).padStart(2, '0') }}</span>{{ stage.name }}
              </button>
            </div>

            <div class="stage-panel" role="tabpanel" :id="`stage-panel-${activeStage}`"
              :aria-labelledby="`stage-tab-${activeStage}`">
              <div class="stage-copy" :key="`copy-${activeStage}`">
                <span class="stage-day mono">DAY {{ currentStage.day }}</span>
                <h3 class="font-callig">{{ currentStage.title }}</h3>
                <p>{{ currentStage.text }}</p>
                <dl>
                  <div><dt class="mono">田野关键词</dt><dd>{{ currentStage.keyword }}</dd></div>
                  <div><dt class="mono">观察重点</dt><dd>{{ currentStage.observation }}</dd></div>
                </dl>
                <ul class="stage-works" :key="`works-${activeStage}`">
                  <li v-for="work in currentStage.works" :key="work">
                    <span class="mono">农事</span>{{ work }}
                  </li>
                </ul>
                <div class="stage-controls">
                  <button type="button" @click="stepStage(-1)" aria-label="上一个生长阶段">←</button>
                  <span class="mono">{{ String(activeStage + 1).padStart(2, '0') }} / {{ String(stages.length).padStart(2, '0') }}</span>
                  <button type="button" @click="stepStage(1)" aria-label="下一个生长阶段">→</button>
                </div>
              </div>
              <figure class="stage-media">
                <transition name="stage-image" mode="out-in">
                  <img :key="currentStage.image" :src="currentStage.image" :alt="currentStage.alt" loading="lazy">
                </transition>
                <span class="stage-wash" aria-hidden="true"></span>
                <figcaption class="mono">从化稻作 / {{ currentStage.name }} / DAY {{ currentStage.day }}</figcaption>
              </figure>
            </div>

            <div class="stage-scale mono" aria-hidden="true">
              <span v-for="(stage, index) in stages" :key="stage.name" :class="{ on: activeStage === index }">
                <i></i><b>D{{ stage.day }}</b>
              </span>
            </div>

            <!-- 对读：米质三则并进同一张表，数字才有参照，也省下一整块版面 -->
            <div class="stage-compare" v-gather="{ dir: 'up', fx: 'fly', delay: 120 }">
              <div class="compare-head">
                <p class="mono">米质对读 / IN COMPARISON</p>
                <p class="mono compare-legend">同一造、同一种做法下的常见差别 · 指标随品种与年份浮动</p>
              </div>
              <div class="compare-grid mono" role="table" aria-label="从化香米与常规籼米的常见差别">
                <div class="compare-row compare-row-head" role="row">
                  <span role="columnheader">项目</span>
                  <span role="columnheader">从化香米 · 丝苗型</span>
                  <span role="columnheader">常规籼米</span>
                </div>
                <div v-for="row in compareRows" :key="row.item" class="compare-row" role="row">
                  <span role="cell">{{ row.item }}</span>
                  <span role="cell">{{ row.ours }}</span>
                  <span role="cell">{{ row.theirs }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ================= 03 农时（节气长卷） =================
         与其余四卷同一骨架：左章节栏 + 右正文。
         长卷改成横向走的一行节气，一屏读完，不再靠滚动推进。 -->
    <section id="chronicle" class="chronicle" aria-labelledby="chronicle-title">
      <div class="section-shell">
        <div class="chapter-grid">
          <header class="chapter-head" v-gather="{ dir: 'up', fx: 'fly' }">
            <span class="chapter-index mono">03</span>
            <span class="chapter-label mono">GROWING CALENDAR / 农时</span>
            <span class="chapter-note">二十四节气，是这片田的另一本日历。</span>
            <span class="chapter-vert font-callig" aria-hidden="true">卷随日行</span>

            <!-- 卷脊：四季起止，把这一卷的时间轴先立在左栏 -->
            <aside class="chapter-spine" aria-label="四季起止">
              <p class="spine-kicker mono">四时起止 / QUARTERS</p>
              <ul class="spine-list">
                <li><b class="mono">02.04</b><span>春 · 立春至谷雨</span></li>
                <li><b class="mono">05.06</b><span>夏 · 立夏至大暑</span></li>
                <li><b class="mono">08.08</b><span>秋 · 立秋至霜降</span></li>
                <li><b class="mono">11.07</b><span>冬 · 立冬至大寒</span></li>
              </ul>
              <p class="spine-foot mono">日期取常年值，实际交节以天文台发布为准。</p>
              <span class="spine-seal font-callig" aria-hidden="true">日行</span>
            </aside>
          </header>

          <ScrollChronicle />
        </div>
      </div>
    </section>

    <!-- ================= 04 出发 ================= -->
    <section id="index" class="explore section-shell" aria-labelledby="explore-title">
      <div class="chapter-grid">
        <header class="chapter-head" v-gather="{ dir: 'right', fx: 'fly' }">
          <span class="chapter-index mono">04</span>
          <span class="chapter-label mono">INDEX / 出发</span>
          <span class="chapter-note">六条小径，通向同一片土地。带 ✳ 的入口需要登录。</span>
          <span class="chapter-vert font-callig" aria-hidden="true">行则将至</span>

          <!-- 卷脊：入口的数目与门类，先给出这一卷的“说明书” -->
          <aside class="chapter-spine" aria-label="入口速记">
            <p class="spine-kicker mono">入口速记 / QUICK COUNT</p>
            <ul class="spine-list">
              <li><b>06</b><span>条小径</span></li>
              <li><b>04</b><span>条需登录</span></li>
              <li><b>03</b><span>类练习</span></li>
              <li><b>02</b><span>条图文入口</span></li>
            </ul>
            <p class="spine-foot mono">指针停在右侧清单上，左边图版就换成那一段路上所见。</p>
            <span class="spine-seal font-callig" aria-hidden="true">行止</span>
          </aside>
        </header>

        <div class="chapter-body">
          <div class="explore-sticky">
            <h2 id="explore-title" class="font-callig" v-gather="{ dir: 'right', fx: 'zoom' }">往田里，<br>再走一步。</h2>
            <p v-gather="{ dir: 'right', fx: 'fly', delay: 100 }">选一个你最好奇的入口。</p>
            <figure class="explore-preview shape-torn sh-tilt-a" v-gather="{ dir: 'up', fx: 'flip', delay: 180 }">
              <transition name="preview" mode="out-in">
                <img :key="exploreItems[activeExplore].image" :src="exploreItems[activeExplore].image"
                  :alt="exploreItems[activeExplore].alt" loading="lazy">
              </transition>
              <!-- 换版时一道纸光横扫过去：图换了，眼睛知道它换了 -->
              <span :key="`wipe-${activeExplore}`" class="preview-wipe" aria-hidden="true"></span>
              <figcaption class="mono">{{ exploreItems[activeExplore].caption }}</figcaption>
            </figure>
            <div class="explore-meta" v-gather="{ dir: 'right', fx: 'fly', delay: 120 }">
              <span class="mono">PLATE {{ String(activeExplore + 1).padStart(2, '0') }} / 06</span>
              <p>图上这段弯道在流溪河上游，两岸的田块顺着水势铺开。</p>
            </div>
            <!-- 六帧索引：把左栏的空档填成可点的缩略图墙，指到哪一张，上面的大图就换哪一张 -->
            <div class="explore-frames" role="list" aria-label="六条小径的图版索引"
              v-gather="{ dir: 'up', fx: 'zoom', delay: 60 }">
              <button v-for="(item, index) in exploreItems" :key="item.to" type="button" class="explore-frame"
                :class="{ on: index === activeExplore }" role="listitem" :aria-label="item.title"
                @mouseenter="activeExplore = index" @focus="activeExplore = index" @click="goExplore(item.to)">
                <img :src="item.image" alt="" loading="lazy">
                <span class="mono">{{ String(index + 1).padStart(2, '0') }}</span>
              </button>
            </div>

            <!-- 三条动线：第一次来的人先走哪条路，把六条小径收成三句话 -->
            <div class="explore-routes" v-gather="{ dir: 'up', fx: 'fly', delay: 160 }">
              <p class="mono">三条动线 / ROUTES</p>
              <ol>
                <li v-for="(route, index) in exploreRoutes" :key="route.label">
                  <b class="mono">{{ ['一', '二', '三'][index] }}</b>
                  <span>{{ route.label }}</span>
                  <em class="mono">{{ route.path }}</em>
                </li>
              </ol>
            </div>
          </div>

          <nav class="explore-index" aria-label="探索平台">
            <p class="explore-index-head mono">六条小径 / SIX PATHS</p>
            <router-link v-for="(item, index) in exploreItems" :key="item.to" :to="item.to" class="explore-row"
              v-gather="{ dir: index % 2 ? 'right' : 'left', fx: 'fly', delay: index * 60 }" @mouseenter="activeExplore = index" @focus="activeExplore = index">
              <span class="explore-number mono">{{ String(index + 1).padStart(2, '0') }}</span>
              <div>
                <span class="explore-en mono">{{ item.en }}<em v-if="item.auth" class="explore-auth" title="登录后可用">✳</em></span>
                <h3 class="font-callig">{{ item.title }}</h3>
                <p>{{ item.description }}</p>
              </div>
              <span class="explore-arrow" aria-hidden="true">↗</span>
            </router-link>
            <!-- 六条小径：末行与左栏动线同底，不再另加收尾说明 -->
          </nav>
        </div>
      </div>
    </section>

    <!-- ================= 05 档案（浓墨一段） ================= -->
    <section id="articles" class="stories" aria-labelledby="stories-title">
      <span class="stories-ridge" aria-hidden="true"></span>
      <div class="section-shell">
        <div class="chapter-grid">
          <header class="chapter-head" v-gather="{ dir: 'down', fx: 'fly' }">
            <span class="chapter-index mono">05</span>
            <span class="chapter-label mono">FIELD ARCHIVE / 档案</span>
            <span class="chapter-note">关于米，值得慢慢读完的事。</span>
            <span class="chapter-vert font-callig" aria-hidden="true">粒粒皆辛苦</span>

            <!-- 卷脊：五个常被问到的检索词，直接接到检索页 -->
            <aside class="chapter-spine" aria-label="归档检索入口">
              <p class="spine-kicker mono">常问五则 / FINDINGS</p>
              <ul class="spine-list spine-links">
                <li v-for="(item, index) in archiveHints" :key="item.q">
                  <router-link :to="{ path: '/search', query: { q: item.q } }">
                    <b class="mono">{{ String(index + 1).padStart(2, '0') }}</b>
                    <span>{{ item.label }}</span>
                  </router-link>
                </li>
              </ul>
              <p class="spine-foot mono">点一条，带着问题进档案库。</p>
              <span class="spine-seal font-callig" aria-hidden="true">入档</span>
            </aside>
          </header>

          <div class="chapter-body">
            <div class="stories-heading" v-gather="{ dir: 'left', fx: 'wipe' }">
              <h2 id="stories-title" class="font-callig">田野档案</h2>
              <p>不追热点，只把一件事讲明白。</p>
            </div>

            <!-- 档案台账条：把抬头到检索框之间的空档做成可点的栏目索引 -->
            <div class="archive-tally">
              <span class="mono"><b>{{ total || list.length }}</b> 篇在册</span>
              <span class="mono"><b>{{ categories.length || 6 }}</b> 个栏目</span>
              <span class="mono">页 {{ String(pageNum).padStart(2, '0') }} / {{ String(Math.max(1, Math.ceil(total / pageSize))).padStart(2, '0') }}</span>
              <ul class="archive-chips" aria-label="按栏目快速筛选">
                <li v-for="category in categories" :key="category.id">
                  <button type="button" :class="{ on: String(categoryId) === String(category.id) }"
                    @click="pickCategory(category.id)">{{ category.name }}</button>
                </li>
              </ul>
            </div>

            <form class="archive-filter" @submit.prevent="searchArticles">
              <label>
                <span class="sr-only">按分类筛选文章</span>
                <select v-model="categoryId" @change="searchArticles">
                  <option value="">全部栏目</option>
                  <option v-for="category in categories" :key="category.id" :value="category.id">{{ category.name }}</option>
                </select>
              </label>
              <label class="archive-search">
                <span class="sr-only">搜索田野档案</span>
                <input v-model="keyword" type="search" maxlength="40" placeholder="搜一个你好奇的问题，例如：香米为什么香">
              </label>
              <button type="submit" class="mono">检索档案 →</button>
            </form>

            <p v-if="loadError" class="archive-notice mono" role="status">// 知识库暂时未能连接，以下为编辑精选内容。</p>

            <div v-if="loading" class="archive-loading" role="status">
              <span class="loading-line"></span><span class="loading-line"></span><span class="loading-line"></span>
              <p class="mono">// 正在检索田野档案…</p>
            </div>

            <template v-else-if="list.length">
              <router-link :to="articleLink(leadArticle)" class="lead-story ink-card" v-gather="{ dir: 'up', fx: 'zoom' }">
                <figure class="shape-fan">
                  <img :src="resolveCover(leadArticle)" :alt="leadArticle.title" loading="lazy">
                  <figcaption class="mono">本期首篇 / EDITORS' PICK</figcaption>
                </figure>
                <div class="lead-story-copy">
                  <span class="story-category mono">{{ leadArticle.categoryName || '风土档案' }}</span>
                  <h3 class="font-callig">{{ leadArticle.title }}</h3>
                  <p>{{ leadArticle.summary }}</p>
                  <div class="story-meta mono">
                    <span>阅读 {{ leadArticle.viewCount || 0 }}</span>
                    <span>全文约 6 分钟</span>
                    <span v-if="leadArticle.aiLabel === 1">AI 辅助整理</span>
                  </div>
                  <span class="read-story">读这篇 <b aria-hidden="true">↗</b></span>
                </div>
              </router-link>

              <div class="story-list">
                <router-link v-for="(article, index) in restArticles" :key="article.id || article.title"
                  :to="articleLink(article)" class="story-row" v-gather="{ dir: index % 2 ? 'right' : 'left', fx: 'fly', delay: index * 60 }">
                  <span class="story-index mono">{{ String(index + 2).padStart(2, '0') }}</span>
                  <span class="story-category mono">{{ article.categoryName || '稻米百科' }}</span>
                  <div class="story-row-main">
                    <h3>{{ article.title }}</h3>
                    <p>{{ article.summary }}</p>
                  </div>
                  <span class="story-views mono">阅读 {{ article.viewCount || 0 }}</span>
                  <span class="story-arrow" aria-hidden="true">↗</span>
                </router-link>
              </div>
            </template>

            <div v-else class="archive-empty">
              <span class="mono">// 未找到这一页</span>
              <h3 class="font-callig">田野很大，换个关键词试试。</h3>
              <button type="button" class="mono" @click="resetFilters">查看全部档案</button>
            </div>

            <nav v-if="total > pageSize" class="archive-pagination mono" aria-label="文章分页">
              <button type="button" :disabled="pageNum === 1" @click="changePage(pageNum - 1)">← 上一页</button>
              <span>{{ String(pageNum).padStart(2, '0') }} / {{ String(Math.ceil(total / pageSize)).padStart(2, '0') }}</span>
              <button type="button" :disabled="pageNum >= Math.ceil(total / pageSize)" @click="changePage(pageNum + 1)">下一页 →</button>
            </nav>
          </div>
        </div>
      </div>
    </section>

    <!-- ================= 卷尾 ================= -->
    <section class="closing" aria-labelledby="closing-title">
      <span class="closing-mark" aria-hidden="true">＊</span>
      <p class="mono" v-gather="{ dir: 'down', fx: 'fly' }">// 下一次端起饭碗时，愿你想起一条河、一阵风，和弯下腰的人。</p>
      <h2 id="closing-title" class="font-callig" v-gather="{ dir: 'up', fx: 'zoom', delay: 120 }">好好吃饭，<br>也认真认识一粒米。</h2>
      <div class="closing-actions" v-gather="{ dir: 'up', fx: 'fly', delay: 260 }">
        <router-link class="mono" to="/quiz">用十道题，测测你懂多少米 <span aria-hidden="true">↗</span></router-link>
        <router-link class="mono" to="/qa">还有一个问题？去问稻香 <span aria-hidden="true">→</span></router-link>
      </div>
      <span class="closing-seal" aria-hidden="true">稻田<br>长卷</span>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { articlePage, categoryList, riceCalendar } from '../api'
import { termToday } from '../data/solarTerms'
import ScrollChronicle from '../components/ScrollChronicle.vue'
import HeroField from '../components/HeroField.vue'
import IntroScene from '../components/IntroScene.vue'

/* 开场：每次会话只播一次，减少动态效果时不播 */
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const showIntro = ref(!reducedMotion && !sessionStorage.getItem('intro-seen'))
const onIntroDone = () => {
  sessionStorage.setItem('intro-seen', '1')
  showIntro.value = false
}
const replayIntro = () => { showIntro.value = true }

const chapters = [
  { id: 'terroir', no: '01', label: '风土' },
  { id: 'growth', no: '02', label: '生长' },
  { id: 'chronicle', no: '03', label: '农时' },
  { id: 'index', no: '04', label: '出发' },
  { id: 'articles', no: '05', label: '档案' }
]
const activeChapter = ref('')
const railOnInk = ref(false)
const railEl = ref(null)
/* 卷首坐标直接展示终值，避免长时间数字滚动干扰阅读。 */
let chapterObserver = null
const scrollToChapter = (id) => {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  document.getElementById(id)?.scrollIntoView({ behavior: reduced ? 'auto' : 'smooth', block: 'start' })
}

/* 轨道压在深色段上时切换为纸色字。
   不跟 activeChapter 走：滚出章节区后（卷尾·纸 / 页脚·墨）颜色状态会与真实底色脱节，
   所以按真实采样判定——整轨看 rail 自身中线，每个章节项看它自己的中线，
   这样轨道横跨「深卷 / 浅卷」交界时，落在纸面上的那一项仍是墨字。 */
const railInkItems = ref({})
const updateRailInk = () => {
  const rail = railEl.value
  if (!rail) return
  const darkRanges = ['terroir', 'chronicle', 'articles']
    .map(id => document.getElementById(id))
    .concat(document.querySelector('.footer'))
    .filter(Boolean)
    .map(el => {
      const r = el.getBoundingClientRect()
      return [r.top, r.bottom]
    })
  const inDark = y => darkRanges.some(([t, b]) => t <= y && b >= y)
  const rr = rail.getBoundingClientRect()
  railOnInk.value = inDark(rr.top + rr.height / 2)
  const map = {}
  rail.querySelectorAll('nav a').forEach((a, i) => {
    const ch = chapters[i]
    if (!ch) return
    const ar = a.getBoundingClientRect()
    map[ch.id] = inDark(ar.top + ar.height / 2)
  })
  railInkItems.value = map
}
let railTick = false
const scheduleRailInk = () => {
  if (railTick) return
  railTick = true
  requestAnimationFrame(() => { railTick = false; updateRailInk() })
}

const stages = [
  {
    name: '育苗', day: '01', title: '一切，从一场唤醒开始。',
    text: '精选的稻种浸水、催芽，再落入秧田。此时渺小的一点绿，已经带着整季收成的可能。',
    keyword: '浸种 / 催芽 / 秧田', observation: '芽齐、根壮，才经得起移栽。',
    works: ['浸种催芽，控温控水', '秧田整地，做畦落谷', '覆膜保温，防倒春寒'],
    image: '/images/seedling-bed.jpg', alt: '秧田里整齐出土的嫩绿秧苗'
  },
  {
    name: '分蘖', day: '25', title: '一株秧，慢慢长成一丛。',
    text: '移栽后的秧苗在节上分出新茎。水层、光照与温度彼此配合，决定未来稻穗的数量。',
    keyword: '浅水 / 日照 / 新茎', observation: '不是越密越好，要留足生长空间。',
    works: ['移栽后浅水返青', '分蘖期追肥一次', '够苗后及时晒田'],
    image: '/images/origin-field.jpg', alt: '水田中郁绿成丛的分蘖期水稻'
  },
  {
    name: '抽穗', day: '70', title: '稻花只开一小会儿。',
    text: '穗从叶鞘中抽出，不起眼的稻花陆续开放。田野最安静的时刻，却是籽粒形成的关键。',
    keyword: '抽穗 / 扬花 / 授粉', observation: '稻花微小，通常选择在上午开放。',
    works: ['保水护穗，不轻易断水', '看天防病，少动多察', '扬花期避开喷药'],
    image: '/images/rice-flower.jpg', alt: '绿色稻穗上开放的细小稻花'
  },
  {
    name: '成熟', day: '105', title: '低头，是饱满留下的重量。',
    text: '灌浆让谷粒逐渐充实，绿色慢慢退场。农人看叶色、捏谷粒，等待水分与风味恰到好处。',
    keyword: '灌浆 / 转黄 / 适收', observation: '收得太早或太晚，都会影响米质。',
    works: ['灌浆期保持湿润', '八成黄时排水晒田', '看天抢晴，适期收割'],
    image: '/images/paddy-sunset.jpg', alt: '夕阳下农人查看已经成熟的稻穗'
  },
  {
    name: '新米', day: '120', title: '田野的最后一章，是饭香。',
    text: '收割、干燥、碾磨之后，稻谷成为新米。恰当储存与烹煮，能让积蓄一季的风味完整留下。',
    keyword: '干燥 / 碾磨 / 储存', observation: '避光、密封，更要留住合适水分。',
    works: ['低温烘干，慢慢降水', '轻碾轻磨，少伤米粒', '避光密封，小份存放'],
    image: '/images/grain-macro.jpg', alt: '双手捧着洁白饱满的新米'
  }
]

const exploreItems = [
  {
    to: '/map', en: 'ORIGIN ATLAS', title: '产地地图',
    description: '沿着流溪河，找到香米生长的村落与田块。',
    image: '/images/aerial-river.jpg', alt: '河流穿过稻田的航拍画面', caption: '流溪河两岸 / 稻区观察'
  },
  {
    to: '/graph', en: 'KNOWLEDGE CONSTELLATION', title: '知识星图',
    description: '从一个词出发，看见品种、农艺与风味如何相连。',
    image: '/images/variety-simiao.jpg', alt: '丝苗米与稻穗的细节', caption: '一粒米里 / 彼此关联的知识'
  },
  {
    to: '/qa', en: 'ASK THE FIELD', title: '智能问答', auth: true,
    description: '把好奇说出来，答案会附上知识来源。',
    image: '/images/qa-book.jpg', alt: '翻开的书本与一碗米饭', caption: '有问有答 / 也有出处'
  },
  {
    to: '/quiz', en: 'FIELD QUIZ', title: '答题闯关', auth: true,
    description: '十道小题，看看你是米饭行家还是田野新手。',
    image: '/images/quiz-basket.jpg', alt: '竹编簸箕中盛满金黄稻谷', caption: '农事小考 / 现在开始'
  },
  {
    to: '/adaptive', en: 'ADAPTIVE DRILL', title: '自适应练习', auth: true,
    description: 'AI 按你的水平出题，答对升难、答错降难。',
    image: '/images/adaptive-cards.jpg', alt: '木桌上扇形散开的稻穗插画知识闪卡与毛笔', caption: '因材施教 / 越练越准'
  },
  {
    to: '/mistakes', en: 'MISTAKE LEDGER', title: '错题本', auth: true,
    description: '把答错的题碾成养分，AI 逐题讲解错因。',
    image: '/images/mistakes-notebook.jpg', alt: '摊开的手账本上有朱砂圈画与批注，旁落稻谷', caption: '错一遍 / 就懂一遍'
  }
]

/* 04 卷动线：第一次来的人先走哪条路 */
const exploreRoutes = [
  { label: '先认田：地图看水土，星图看关系', path: '/map → /graph' },
  { label: '再读米：档案读细节，问答补空白', path: '/articles → /qa' },
  { label: '最后练：闯关摸底，错题本收尾', path: '/quiz → /mistakes' }
]

/* 05 卷卷脊：五个常被问到的检索词 */
const archiveHints = [
  { q: '香米为什么香', label: '香米为什么香' },
  { q: '稻鸭共作', label: '稻鸭共作怎么种' },
  { q: '丝苗米', label: '丝苗米是什么米' },
  { q: '新米储存', label: '新米怎么存' },
  { q: '煲仔饭', label: '煲仔饭的火候' }
]

/* 02 卷对读表：把自家米放回同类里看 */
const compareRows = [
  { item: '粒形', ours: '细长，长宽比 3.2 以上', theirs: '中长，长宽比 2.6 上下' },
  { item: '垩白度', ours: '≤ 4.5%，白心少、断面透光', theirs: '8—12%，白心常见' },
  { item: '直链淀粉', ours: '15—18%，爽口不粘', theirs: '20% 上下，偏软' },
  { item: '胶稠度', ours: '60—70 mm，冷后不回生', theirs: '50 mm 上下，冷后易硬' },
  { item: '香气', ours: '蒸煮时有淡淡芋香', theirs: '基本无香' }
]

const editorPicks = [
  {
    title: '香米为什么香？从一粒稻谷里的香气说起',
    summary: '香气不是添加出来的。品种、土壤、成熟度与储存方式，共同决定了一锅饭揭开锅盖时的第一缕香。',
    categoryName: '品种图鉴', coverImage: '/images/variety-xiangzhan.jpg', viewCount: 1286
  },
  {
    title: '流溪河的水，怎样走进一块稻田？',
    summary: '顺着水系与地势，看懂从化稻作区的灌溉智慧。',
    categoryName: '产地风土', coverImage: '/images/river-valley.jpg', viewCount: 936
  },
  {
    title: '稻花并不香，为什么依然值得等待？',
    summary: '短暂的扬花期，决定了稻谷能否顺利灌浆成熟。',
    categoryName: '农事四季', coverImage: '/images/rice-flower.jpg', viewCount: 754
  },
  {
    title: '新米到家，怎样存住这一季的风味？',
    summary: '温度、湿度与密封方式，都是饭香能否留住的细节。',
    categoryName: '储存选购', coverImage: '/images/rice-jar.jpg', viewCount: 681
  },
  {
    title: '一锅煲仔饭，火候到底改变了什么？',
    summary: '从淀粉糊化到锅底饭焦，讲清一锅饭里的物理与化学。',
    categoryName: '米食厨房', coverImage: '/images/claypot-moody.jpg', viewCount: 1102
  }
]

const activeStage = ref(0)
const activeExplore = ref(0)
const currentStage = computed(() => stages[activeStage.value])
const router = useRouter()
const goExplore = (to) => router.push(to)
const stepStage = (direction) => {
  activeStage.value = (activeStage.value + direction + stages.length) % stages.length
  document.getElementById(`stage-tab-${activeStage.value}`)?.focus({ preventScroll: true })
}

const rice = ref({
  title: '晚造新米登场，先别急着多放水。',
  date: '十一月 · 晚造',
  excerpt: '新米含水量通常比陈米高，淘洗后不妨少放一点水，让米粒保留分明的口感。',
  advice: ''
})

/* 当日的节气定位：日期用常年值，只作阅读节奏，不作农事依据 */
const term = termToday()

const list = ref(editorPicks)
const categories = ref([])
const categoryId = ref('')
const keyword = ref('')
const pageNum = ref(1)
const pageSize = 5
const total = ref(0)
const loading = ref(false)
const loadError = ref(false)
const leadArticle = computed(() => list.value[0])
const restArticles = computed(() => list.value.slice(1))

const resolveCover = (article) => {
  const cover = article.coverImage
  if (!cover) return '/images/variety-simiao.jpg'
  if (cover.startsWith('/') || cover.startsWith('http')) return cover
  return `/images/${cover.replace(/\.jpg$/, '')}.jpg`
}
const articleLink = (article) => article.id ? `/article/${article.id}` : '/articles'

const load = async () => {
  loading.value = true
  loadError.value = false
  try {
    const res = await articlePage({
      pageNum: pageNum.value,
      pageSize,
      categoryId: categoryId.value || undefined,
      keyword: keyword.value.trim() || undefined
    })
    list.value = res.records || []
    total.value = res.total || 0
  } catch {
    loadError.value = true
    total.value = 0
    const term = keyword.value.trim().toLowerCase()
    list.value = pageNum.value === 1
      ? editorPicks.filter(article => !term || `${article.title}${article.summary}`.toLowerCase().includes(term))
      : []
  } finally {
    loading.value = false
  }
}

const searchArticles = () => {
  pageNum.value = 1
  load()
}
const pickCategory = (id) => {
  categoryId.value = String(categoryId.value) === String(id) ? '' : id
  searchArticles()
}
const resetFilters = () => {
  categoryId.value = ''
  keyword.value = ''
  pageNum.value = 1
  load()
}
const changePage = (page) => {
  pageNum.value = page
  load()
  scrollToArticles()
}
const scrollToArticles = () => {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  document.getElementById('articles')?.scrollIntoView({ behavior: reduced ? 'auto' : 'smooth' })
}

onMounted(async () => {
  riceCalendar().then(data => {
    if (data?.title) rice.value = { ...rice.value, ...data }
  }).catch(() => {})
  try {
    categories.value = await categoryList()
  } catch {
    categories.value = []
  }
  await load()

  chapterObserver = new IntersectionObserver(entries => {
    for (const entry of entries) {
      if (entry.isIntersecting) activeChapter.value = entry.target.id
    }
  }, { rootMargin: '-45% 0px -50% 0px' })
  chapters.forEach(chapter => {
    const section = document.getElementById(chapter.id)
    if (section) chapterObserver.observe(section)
  })

  updateRailInk()
  window.addEventListener('scroll', scheduleRailInk, { passive: true })
  window.addEventListener('resize', scheduleRailInk, { passive: true })
})
onUnmounted(() => {
  chapterObserver?.disconnect()
  window.removeEventListener('scroll', scheduleRailInk)
  window.removeEventListener('resize', scheduleRailInk)
})
</script>

<style scoped>
/* ============================================================
   首页 · 墨田长卷
   卷首（纸）— 01 风土（墨）— 02 生长（纸）— 03 农时（墨）
            — 04 出发（纸）— 05 档案（墨）— 卷尾（纸）
   ============================================================ */
.ink-scroll {
  --page-pad: clamp(20px, 4.6vw, 82px);
  --section-space: clamp(54px, 5.4vw, 92px);
  --vert-ink: rgba(33, 31, 25, .34);
  color: var(--ink);
}
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }
.section-shell { padding-inline: var(--page-pad); }

/* ---------- 竖排章节轨道 ---------- */
.chapter-rail {
  position: fixed; left: 16px; top: 50%; transform: translateY(-50%);
  z-index: 40;
  display: flex; flex-direction: column; align-items: center; gap: 18px;
  color: var(--muted); font-size: 9px; letter-spacing: .2em;
}
.rail-mark { color: var(--cinnabar); font-family: var(--serif); font-size: 13px; }
.chapter-rail nav { display: flex; flex-direction: column; gap: 24px; }
.chapter-rail nav a {
  position: relative;
  display: flex; flex-direction: column; align-items: center; gap: 6px;
  padding: 5px 3px;
  color: var(--ink-2); font-size: 12px; letter-spacing: .14em;
  transition: color var(--dur-fast);
}
.chapter-rail nav a b { font-size: 12px; font-weight: 500; color: var(--ink); transition: color var(--dur-fast); }
.chapter-rail nav a::after {
  content: ""; position: absolute; top: 0; right: -7px;
  width: 1px; height: 0; background: linear-gradient(180deg, var(--ink), var(--cinnabar));
  transition: height var(--dur-base) var(--ease-brush);
}
.chapter-rail nav a:hover, .chapter-rail nav a.active { color: var(--ink); }
.chapter-rail nav a.active b, .chapter-rail nav a:hover b { color: var(--cinnabar); }
.chapter-rail nav a.active::after { height: 100%; }
.rail-coordinate { color: var(--paper-muted); font-size: 10px; }
/* 深墨段里落在浓墨底上的那一项改用纸色与提亮朱砂，否则序号整排看不清。
   逐项判定，白黑交界处不会把纸面上的项一起漂白。 */
.chapter-rail nav a.ink { color: rgba(250, 246, 234, .9); text-shadow: 0 1px 3px rgba(0, 0, 0, .45); }
.chapter-rail nav a.ink b { font-size: 11px; color: rgba(250, 246, 234, .74); }
.chapter-rail nav a.ink:hover,
.chapter-rail nav a.ink.active { color: var(--paper-warm); }
.chapter-rail nav a.ink.active b,
.chapter-rail nav a.ink:hover b { color: #f7a48c; font-weight: 600; }
.chapter-rail nav a.ink::after { background: linear-gradient(180deg, var(--paper-warm), #f29273); }
.chapter-rail.on-ink .rail-mark { color: #f29273; }
.chapter-rail.on-ink .rail-coordinate { color: rgba(250, 246, 234, .58); }

/* ---------- 卷首 ---------- */
.hero { position: relative; min-height: 94vh; display: flex; padding: clamp(76px, 9vh, 120px) var(--page-pad) 48px; }

/* 重播开场：卷首右上角的墨底印章按钮。金线刻度盘双环反向慢旋 + 朱砂弧，
   悬停时暖光自盘心漫开、弧线加粗，入场后有一次扫光提示。 */
.intro-replay {
  position: absolute;
  top: clamp(10px, 1.8vh, 20px);
  right: var(--page-pad);
  z-index: 6;
  isolation: isolate;
  overflow: hidden;
  display: inline-flex; align-items: center; gap: 13px;
  padding: 8px 24px 8px 9px;
  border: 1px solid rgba(198, 160, 100, .42);
  border-radius: 999px;
  background: linear-gradient(152deg, #2e2820 0%, #1b1710 62%, #0f0d09 100%);
  color: #f6efdf;
  cursor: pointer;
  box-shadow:
    0 1px 0 rgba(255, 244, 220, .16) inset,
    0 0 0 1px rgba(0, 0, 0, .28),
    0 20px 38px -24px rgba(24, 20, 14, .95);
  animation: ir-in 560ms var(--ease-out) .9s both;
  transition: transform 240ms var(--ease-out), box-shadow 240ms var(--ease-out), border-color 240ms;
}
/* 暖光：悬停时自盘心向文字方向漫开 */
.intro-replay::before {
  content: "";
  position: absolute; inset: 0; z-index: -1;
  border-radius: inherit;
  background: radial-gradient(70% 140% at 18% 50%, rgba(201, 96, 58, .55) 0%, rgba(201, 96, 58, 0) 68%);
  opacity: 0;
  transition: opacity 320ms var(--ease-out);
}
/* 入场后一次扫光：只跑一遍，不常驻 */
.intro-replay::after {
  content: "";
  position: absolute; top: -30%; bottom: -30%; left: -40%;
  width: 34%;
  background: linear-gradient(100deg, transparent, rgba(255, 240, 208, .34), transparent);
  transform: skewX(-18deg);
  opacity: 0;
  pointer-events: none;
  animation: ir-sweep 900ms var(--ease-out) 1.7s 1 both;
}
.intro-replay:hover {
  border-color: rgba(226, 138, 96, .8);
  transform: translateY(-2px);
  box-shadow:
    0 1px 0 rgba(255, 244, 220, .22) inset,
    0 0 0 1px rgba(0, 0, 0, .3),
    0 26px 44px -24px rgba(24, 20, 14, 1),
    0 0 22px -6px rgba(201, 96, 58, .55);
}
.intro-replay:hover::before { opacity: 1; }
.intro-replay:active { transform: translateY(0) scale(.985); }
.intro-replay:focus-visible { outline: 2px solid #e2b877; outline-offset: 3px; }

.ir-dial { position: relative; display: grid; place-items: center; flex: none; width: 42px; height: 42px; }
.ir-ring { position: absolute; inset: 0; width: 100%; height: 100%; }
.ir-ring circle { fill: none; transform-origin: 24px 24px; }
/* 外圈：细密刻度，慢转 */
.ir-ticks { animation: ir-spin 26s linear infinite; }
.ir-ticks circle {
  stroke: rgba(226, 190, 132, .5);
  stroke-width: 2;
  stroke-dasharray: 1 7.4;
  stroke-linecap: round;
  transition: stroke 280ms;
}
/* 内圈：朱砂弧，反向转得更快 */
.ir-arcs { animation: ir-spin 9s linear infinite reverse; }
.ir-arcs circle {
  stroke: #d9583a;
  stroke-width: 1.8;
  stroke-dasharray: 26 106;
  stroke-linecap: round;
  filter: drop-shadow(0 0 3px rgba(217, 88, 58, .55));
  transition: stroke-width 280ms var(--ease-out), stroke 280ms;
}
.intro-replay:hover .ir-ticks circle { stroke: rgba(244, 214, 160, .85); }
.intro-replay:hover .ir-arcs circle { stroke-width: 2.6; stroke: #f0703f; }
.ir-glyph {
  position: relative; z-index: 1;
  font-family: var(--sans); font-size: 18px; line-height: 1;
  color: #f3c9a2;
  transition: color 260ms, transform 460ms var(--ease-out);
}
.intro-replay:hover .ir-glyph { color: #ffd7b0; transform: rotate(-180deg); }

.ir-label { display: flex; flex-direction: column; align-items: flex-start; gap: 4px; line-height: 1.05; text-align: left; }
.ir-label b {
  font-family: var(--callig); font-weight: 400;
  font-size: 17px; letter-spacing: .16em;
  color: #f8f1e0;
  text-shadow: 0 1px 6px rgba(0, 0, 0, .45);
  transition: color 260ms;
}
.ir-label i {
  font-style: normal;
  font-size: 8px; letter-spacing: .26em;
  color: rgba(240, 224, 194, .5);
  transition: color 260ms;
}
.intro-replay:hover .ir-label b { color: #fffaf0; }
.intro-replay:hover .ir-label i { color: rgba(255, 214, 176, .78); }

@keyframes ir-spin { to { transform: rotate(360deg); } }
@keyframes ir-in {
  from { opacity: 0; transform: translateY(-14px) scale(.9); }
  60% { opacity: 1; }
  to { opacity: 1; transform: none; }
}
@keyframes ir-sweep {
  0% { left: -40%; opacity: 0; }
  18% { opacity: 1; }
  70% { opacity: .9; }
  100% { left: 112%; opacity: 0; }
}

.hero-scroll {
  position: relative; flex: 1;
  display: grid;
  grid-template-columns: minmax(0, 6fr) minmax(0, 5fr);
  gap: clamp(28px, 4vw, 74px);
  align-items: center;
  padding: 34px clamp(20px, 2.6vw, 46px);
}
/* 上下卷轴：细墨线 + 两端轴头 */
.scroll-axis { position: absolute; left: 0; right: 0; height: 1px; background: linear-gradient(90deg, transparent, var(--ink-40) 12%, var(--ink-40) 88%, transparent); }
.scroll-axis::before, .scroll-axis::after {
  content: ""; position: absolute; top: -3px;
  width: 7px; height: 7px;
  background: var(--ink);
  border-radius: 1px;
}
.scroll-axis::before { left: 0; }
.scroll-axis::after { right: 0; }
.axis-top { top: 0; }
.axis-bottom { bottom: 0; }

.hero-copy { display: flex; flex-direction: column; align-items: flex-start; position: relative; z-index: 1; }
.hero-kicker {
  display: flex; align-items: center; gap: 14px; flex-wrap: wrap;
  color: var(--muted); font-size: 10px; letter-spacing: .2em;
}
.hero-kicker span:first-child { color: var(--cinnabar-deep); font-family: var(--serif); letter-spacing: .3em; }
.kicker-rule { width: 34px; height: 1px; background: var(--ink-40); }
.live-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--green); box-shadow: 0 0 0 3px rgba(91, 115, 83, .18); }

/* 匾额式书法题字 */
.hero-title {
  margin: clamp(30px, 5vh, 62px) 0 0;
  font-weight: 400;
  font-size: clamp(78px, 11vw, 178px);
  line-height: .92;
  letter-spacing: .02em;
  color: var(--ink-strong);
  animation: clip-reveal 1.1s var(--ease-brush) both;
  position: relative;
}
.hero-title::after {
  content: "";
  position: absolute;
  left: -.08em; top: 54%;
  width: 1.15em; height: .82em;
  background: radial-gradient(ellipse at center, rgba(33, 31, 25, .075), transparent 68%);
  filter: blur(10px);
  z-index: -1;
  pointer-events: none;
}
.title-line { display: block; white-space: nowrap; }
.line-two { margin-left: clamp(24px, 5vw, 96px); color: var(--ink); }
.line-two::after { content: "。"; color: var(--cinnabar); font-size: .55em; }

.hero-intro { margin-top: clamp(26px, 4vh, 50px); max-width: 470px; }
.hero-intro p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 15px; line-height: 2.05; }
.hero-intro p::first-letter { color: var(--cinnabar-deep); font-family: var(--callig); font-size: 22px; }
.hero-actions { display: flex; align-items: center; gap: 28px; margin-top: 32px; flex-wrap: wrap; }

/* 主按钮：纸底墨框，悬停墨自下浸上 */
.pulse-button {
  position: relative;
  isolation: isolate;
  overflow: hidden;
  display: inline-flex; align-items: center; gap: 14px;
  min-height: 54px; padding: 0 28px;
  border: 1px solid var(--ink);
  border-radius: 2px;
  background: var(--paper-warm);
  color: var(--ink);
  font-family: var(--sans); font-size: 14px; letter-spacing: .1em;
  cursor: pointer;
  box-shadow: 0 1px 0 rgba(33, 31, 25, .18);
  transition: color .28s ease, transform var(--dur-fast), box-shadow var(--dur-fast);
}
.pulse-button::before {
  content: "";
  position: absolute; inset: 0; z-index: -1;
  background: var(--ink);
  transform: scaleY(0);
  transform-origin: center bottom;
  transition: transform .46s var(--ease-brush);
}
.pulse-button:hover { color: var(--paper-warm); transform: translateY(-1px); box-shadow: var(--shadow-hover); }
.pulse-button:hover::before { transform: scaleY(1); }
.pulse-button:active { transform: translateY(0); }
.ghost-link {
  display: inline-flex; gap: 24px; align-items: center;
  min-height: 48px;
  border-bottom: 1px solid var(--line-strong);
  color: var(--ink-2); font-size: 14px;
  transition: gap var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.ghost-link:hover { gap: 36px; color: var(--green-deep); border-color: var(--green); }

.hero-coordinate {
  display: flex; gap: clamp(18px, 2.6vw, 44px); flex-wrap: wrap;
  margin-top: clamp(28px, 4.6vh, 54px);
  padding-top: 18px;
  border-top: 1px solid var(--line-strong);
  color: var(--muted); font-size: 11px; letter-spacing: .06em;
}
.hero-coordinate b {
  margin-right: 8px;
  color: var(--cinnabar-deep);
  font-family: var(--serif); font-weight: 600; font-size: 15px;
}

/* 画心：照片裱在纸本上，略作水墨设色（撕边后由外层投影） */
.hero-media { position: relative; margin: 0; z-index: 2; filter: drop-shadow(0 20px 26px rgba(33, 31, 25, .26)); }
.media-mount {
  position: relative;
  margin: 0;
  padding: 13px 13px 46px;
  background:
    linear-gradient(180deg, rgba(255, 253, 246, .92), rgba(250, 246, 234, .98));
  border: 1px solid var(--line-strong);
  box-shadow:
    0 1px 0 rgba(255, 253, 246, .8) inset,
    0 2px 0 rgba(33, 31, 25, .06),
    0 26px 50px -32px rgba(33, 31, 25, .6);
  transform: rotate(-.5deg);
  transition: transform .5s var(--ease-brush), box-shadow .5s;
}
.hero-media:hover .media-mount { transform: rotate(0deg) translateY(-3px); box-shadow: 0 34px 60px -32px rgba(33, 31, 25, .65); }
.media-mount img {
  width: 100%;
  aspect-ratio: 4 / 3.05;
  object-fit: cover;
  filter: grayscale(.5) sepia(.16) contrast(1.03) brightness(1.05) saturate(.72);
  display: block;
}
/* 纸色与墨色两层薄纱，让照片融进宣纸 */
.media-wash { position: absolute; inset: 13px 13px 46px; pointer-events: none; background: linear-gradient(180deg, rgba(250, 246, 234, .1), rgba(250, 246, 234, .28) 62%, rgba(33, 31, 25, .18)); mix-blend-mode: multiply; }
.media-ink {
  position: absolute; inset: 13px 13px 46px; pointer-events: none;
  background:
    radial-gradient(50% 40% at 12% 8%, rgba(33, 31, 25, .28), transparent 62%),
    radial-gradient(40% 34% at 92% 96%, rgba(33, 31, 25, .24), transparent 66%);
  mix-blend-mode: multiply;
  opacity: .7;
}
.media-mount figcaption {
  position: absolute; left: 26px; right: 26px; bottom: 22px;
  display: flex; justify-content: space-between; gap: 12px;
  color: var(--muted); font-size: 9px; letter-spacing: .14em;
}
.media-mount figcaption span:first-child { color: var(--cinnabar-deep); letter-spacing: .2em; }

/* 朱砂方印：稻香 */
.hero-seal {
  position: absolute;
  right: -22px; top: -26px;
  width: 82px; height: 82px;
  display: grid; place-items: center;
  writing-mode: vertical-rl;
  border: 2px solid var(--cinnabar);
  border-radius: 3px;
  background: rgba(250, 246, 234, .86);
  color: var(--cinnabar-deep);
  font-size: 26px; line-height: 1.05; letter-spacing: .08em;
  transform: rotate(3deg);
  box-shadow: inset 0 0 0 2px var(--paper), inset 0 0 0 4px rgba(166, 51, 31, .7);
  animation: seal-fall .6s var(--ease-out) .8s both;
  z-index: 3;
}
@keyframes seal-fall {
  0% { opacity: 0; transform: scale(1.7) rotate(-8deg); filter: blur(4px); }
  62% { opacity: 1; transform: scale(.94) rotate(4deg); filter: blur(0); }
  100% { opacity: .92; transform: scale(1) rotate(3deg); }
}
.hero-folio { position: absolute; right: 4px; bottom: -24px; color: var(--paper-muted); font-size: 9px; letter-spacing: .18em; }

.hero-enter { opacity: 0; animation: rise-in 260ms var(--ease-out) forwards; }
.enter-1 { animation-delay: 0ms; }
.enter-2 { animation-delay: 20ms; }
.enter-3 { animation-delay: 40ms; }
.enter-4 { animation-delay: 40ms; }

/* ---------- 跑马灯：墨线分幅 ---------- */
.signal-strip { position: relative; overflow: hidden; border-block: 1px solid var(--line); background: rgba(33, 31, 25, .018); }
.ticker-track { display: flex; width: max-content; padding: 18px 0; animation: ticker-roll 34s linear infinite; }
.signal-strip:hover .ticker-track,
.signal-strip:focus-within .ticker-track { animation-play-state: paused; }
.signal-strip:focus-visible { outline: 2px solid var(--green); outline-offset: -2px; }
.ticker-segment { color: var(--muted); font-size: 11px; letter-spacing: .16em; white-space: nowrap; }
.ticker-segment i { display: inline-block; width: 5px; height: 5px; margin: 0 18px; background: var(--cinnabar); font-size: 0; line-height: 0; vertical-align: middle; transform: rotate(-4deg); opacity: .8; }

/* ---------- 章节骨架 ---------- */
/* 章节栏与正文同高：卷脊要顺着章节栏一直落到段尾，才能把那段留白吃住 */
.chapter-grid { display: grid; grid-template-columns: minmax(200px, 1fr) minmax(0, 4fr); gap: clamp(24px, 3.4vw, 64px); align-items: stretch; }
/* 大卷号与右栏大标题顶部对齐：两条各自 8 / 10px 的起点差正好抵掉 2px 分隔线与字体行间 */
.chapter-body { padding-top: 10px; }
.chapter-head {
  position: relative;
  display: flex; flex-direction: column;
  padding-top: 8px;
  border-top: 2px solid var(--ink);
}
.chapter-head::before {
  content: ""; position: absolute; top: -2px; left: 0;
  width: 54px; height: 2px; background: var(--cinnabar);
}
.chapter-index { display: block; font-size: clamp(58px, 6vw, 100px); line-height: 1; color: var(--ink-15); letter-spacing: .04em; }
.chapter-label { display: block; margin-top: 16px; color: var(--green); font-size: 10px; letter-spacing: .22em; }
.chapter-note { display: block; margin-top: 10px; max-width: 210px; color: var(--ink-3); font-size: 12.5px; line-height: 1.85; }
.chapter-extra { display: block; margin-top: 22px; padding-top: 14px; max-width: 196px; border-top: 1px solid var(--line); color: var(--ink-3); font-size: 12px; line-height: 2; letter-spacing: .02em; }
.chapter-vert {
  position: absolute; right: -8px; top: 10px;
  writing-mode: vertical-rl;
  font-size: clamp(18px, 1.55vw, 25px);
  letter-spacing: .32em;
  color: var(--vert-ink);
  padding-left: 12px;
  border-left: 1px solid var(--ink-15);
  pointer-events: none;
}
/* ---------- 卷脊：章节栏的纵向边注 ----------
   章节栏从标题到段尾原本是一条 700–1000px 的纯空白。
   这里给一条带刻度的竖线，把常数、日历、检索词挂在上面：
   信息在上、注脚与印章压到段尾，中间那段竖线本身就是“卷脊”。 */
.chapter-spine {
  position: relative;
  flex: 1 1 auto;
  display: flex; flex-direction: column;
  min-height: 0;
  margin-top: clamp(26px, 3.2vw, 44px);
  padding-left: 15px;
  border-left: 1px solid var(--line-strong);
}
/* 卷脊上的刻度：每 56px 一道小横线，像旧档案的装订孔 */
.chapter-spine::before {
  content: ""; position: absolute; left: -1px; top: 0; bottom: 0;
  width: 5px;
  pointer-events: none;
  background: repeating-linear-gradient(180deg, var(--line) 0 1px, transparent 1px 56px);
}
.spine-kicker { margin: 0 0 clamp(14px, 1.8vw, 22px); color: var(--gold-ink); font-size: 9.5px; letter-spacing: .2em; }
.spine-list { display: flex; flex-direction: column; gap: clamp(12px, 1.5vw, 20px); margin: 0; padding: 0; list-style: none; }
.spine-list li { position: relative; display: flex; flex-direction: column; gap: 4px; }
.spine-list li::before {
  content: ""; position: absolute; left: -15px; top: .62em;
  width: 8px; height: 1px; background: var(--line-strong);
}
.spine-list b {
  color: var(--ink-strong);
  font-family: var(--display); font-weight: 400; font-size: 19px;
  line-height: 1.2; letter-spacing: .04em;
  transition: color var(--dur-fast);
}
.spine-list span { color: var(--ink-3); font-size: 11.5px; line-height: 1.7; letter-spacing: .02em; }
/* 检索词是链接：悬停整条上色，箭头从左侧长出来 */
.spine-links li a { display: flex; flex-direction: column; gap: 4px; color: inherit; }
.spine-links li a:hover b { color: var(--green-deep); }
.spine-links li a:hover span { color: var(--ink); }
.spine-foot {
  margin: auto 0 0;
  padding-top: clamp(16px, 2.2vw, 30px);
  max-width: 176px;
  color: var(--muted); font-size: 9.5px; line-height: 1.95; letter-spacing: .04em;
}
.spine-seal {
  align-self: flex-start;
  margin-top: 18px;
  padding: 6px 4px;
  writing-mode: vertical-rl;
  border: 1px solid rgba(166, 51, 31, .45);
  color: var(--cinnabar-deep);
  font-size: 13px; line-height: 1.4; letter-spacing: .24em;
}
/* 墨段里朱砂要提亮，否则浓墨底上看不出那是一枚印 */
#terroir .spine-seal,
#articles .spine-seal { color: #e7a189; border-color: rgba(231, 161, 137, .42); }
/* 卷脊逐条落定：等章节头整体揭完再一条条推出来，与 v-gather 的节奏接上 */
.chapter-head.gathered .spine-kicker,
.chapter-head.gathered .spine-list li,
.chapter-head.gathered .spine-foot,
.chapter-head.gathered .spine-seal { animation: spine-in .56s var(--ease-out) both; }
.chapter-head.gathered .spine-list li:nth-child(1) { animation-delay: .10s; }
.chapter-head.gathered .spine-list li:nth-child(2) { animation-delay: .16s; }
.chapter-head.gathered .spine-list li:nth-child(3) { animation-delay: .22s; }
.chapter-head.gathered .spine-list li:nth-child(4) { animation-delay: .28s; }
.chapter-head.gathered .spine-list li:nth-child(5) { animation-delay: .34s; }
.chapter-head.gathered .spine-foot { animation-delay: .40s; }
.chapter-head.gathered .spine-seal { animation-delay: .48s; }
@keyframes spine-in {
  from { opacity: 0; transform: translateX(-12px); }
  to { opacity: 1; transform: none; }
}

#terroir .chapter-label { color: var(--qing); }
/* 墨段（01 风土 / 05 档案）里大卷号与竖排字提亮，纸段沿用墨色默认值 */
#terroir .chapter-index,
#articles .chapter-index { color: rgba(250, 246, 234, .28); }

/* ---------- 03 农时：墨段（与 01/05 同属墨章） ----------
   与另四卷共用 chapter-grid 骨架；正文是一屏高的节气卷。 */
.chronicle {
  position: relative;
  color: var(--ink);
  --ink: #f2ecdd;
  --ink-strong: #fffdf7;
  --ink-2: #ded4bd;
  --ink-3: rgba(250, 246, 234, .84);
  --muted: rgba(250, 246, 234, .76);
  --gold: #d9bb7f;
  --gold-ink: #ecd8a6;
  --gold-soft: #f4e6c2;
  --green: #93ae84;
  --green-deep: #a9c39b;
  --cinnabar-soft: #f4c9b6;
  --paper-muted: rgba(250, 246, 234, .58);
  --line: rgba(250, 246, 234, .18);
  --line-strong: rgba(250, 246, 234, .40);
  --ink-15: rgba(250, 246, 234, .16);
  --ink-40: rgba(250, 246, 234, .40);
  --vert-ink: rgba(250, 246, 234, .38);
  background:
    radial-gradient(46rem 26rem at 82% 6%, rgba(250, 246, 234, .05), transparent 64%),
    linear-gradient(180deg, #1b1912 0%, #14130d 46%, #1b1912 100%);
  border-block: 1px solid rgba(250, 246, 234, .14);
  overflow: clip;
}
.chronicle::before {
  content: "";
  position: absolute; inset: -2%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(248deg,
      rgba(250, 246, 234, .07) 0%,
      rgba(250, 246, 234, .022) 24%,
      transparent 44%,
      transparent 58%,
      rgba(217, 187, 127, .03) 78%,
      rgba(217, 187, 127, .075) 100%);
  animation: aura-drift 23s ease-in-out infinite alternate;
}
.chronicle .chapter-head,
.chronicle .chapter-body { position: relative; z-index: 1; }
#chronicle .chapter-label { color: var(--green); }
#chronicle .chapter-index { color: rgba(250, 246, 234, .28); }
#chronicle .spine-seal { color: #e7a189; border-color: rgba(231, 161, 137, .42); }

/* ---------- 01 风土：浓墨一段（卷序 01 墨 → 02 纸 → 03 墨 → 04 纸 → 05 墨） ---------- */
.manifesto {
  position: relative;
  padding-block: var(--section-space);
  color: var(--ink);
  /* 墨段：纸底文字变量整体反相，段内元素按变量走即可 */
  --ink: #f2ecdd;
  --ink-strong: #fffdf7;
  --ink-2: #ded4bd;
  --ink-3: rgba(250, 246, 234, .84);
  --muted: rgba(250, 246, 234, .76);
  --gold: #d9bb7f;
  --gold-ink: #ecd8a6;
  --gold-soft: #f4e6c2;
  --paper-muted: rgba(250, 246, 234, .62);
  --line: rgba(250, 246, 234, .18);
  --line-strong: rgba(250, 246, 234, .42);
  --green: #93ae84;
  --green-deep: #a9c39b;
  --qing: #a8c1c5;
  --ink-15: rgba(250, 246, 234, .16);
  --ink-40: rgba(250, 246, 234, .40);
  --vert-ink: rgba(250, 246, 234, .38);
  background:
    linear-gradient(112deg, rgba(250, 246, 234, .05) 0%, transparent 36%, transparent 64%, rgba(217, 187, 127, .05) 100%),
    linear-gradient(180deg, #1b1912, #17160f 48%, #1d1b14);
  border-block: 1px solid rgba(250, 246, 234, .14);
  overflow: hidden;
}
/* 卷内自有气韵：墨气沿对角缓慢漂移呼吸。
   只用线性渐变（没有圆心半径），彻底避开“纸上一枚圆盘”的老问题 */
.manifesto::before {
  content: "";
  position: absolute; inset: -1%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(112deg,
      rgba(250, 246, 234, .10) 0%,
      rgba(250, 246, 234, .03) 22%,
      transparent 42%,
      transparent 58%,
      rgba(217, 187, 127, .035) 78%,
      rgba(217, 187, 127, .09) 100%);
  animation: aura-drift 24s ease-in-out infinite alternate;
}
/* 段内那张「今日稻事」仍是纸卡：把文字变量还原成墨，否则白底浅字 */
.manifesto .field-note {
  --ink: #211f19;
  --ink-2: #2a261f;
  --ink-3: #3c362a;
  --muted: #443e30;
  --gold-ink: #55401a;
  --paper-muted: #4c4638;
  --line: rgba(33, 31, 25, .14);
  --line-strong: rgba(33, 31, 25, .32);
  color: var(--ink);
}
.manifesto-grid { display: grid; grid-template-columns: minmax(0, 1.1fr) minmax(0, .9fr); gap: clamp(24px, 3vw, 56px); align-items: start; }
.manifesto h2 {
  margin: 0;
  font-weight: 400;
  font-size: clamp(38px, 4.4vw, 72px);
  line-height: 1.12;
  letter-spacing: .03em;
  color: var(--ink-strong);
}
.manifesto h2 span { position: relative; color: var(--gold); }
.manifesto h2 span::after {
  content: ""; position: absolute; left: 0; right: 0; bottom: -.06em; height: 2px;
  background: linear-gradient(90deg, var(--gold), transparent 92%);
  opacity: .55;
}
.manifesto-left { min-width: 0; }
.manifesto-left .lead-paragraph { margin: 0; color: var(--ink); font-family: var(--serif); font-size: 15.5px; line-height: 1.95; }
.manifesto-left p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 13.5px; line-height: 1.95; }
.manifesto-left .ink-link { align-self: flex-start; }

/* 四录通栏：水、土、时、米，横在文字与图组之间，兼作两段的分隔 */
.manifesto-left { display: flex; flex-direction: column; gap: clamp(12px, 1.4vw, 18px); }
.terroir-notes {
  display: grid; grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: clamp(8px, 1.1vw, 16px);
  margin: clamp(14px, 1.6vw, 20px) 0 0; padding: 0 0 2px; list-style: none;
  border-top: 1px solid var(--line-strong);
}
.terroir-notes li { display: flex; flex-direction: column; gap: 6px; padding-top: 11px; }
.terroir-notes b { font-weight: 400; font-size: clamp(19px, 1.6vw, 24px); line-height: 1; color: var(--ink-strong); letter-spacing: .08em; }
.terroir-notes b::after { content: ""; display: block; width: 18px; height: 1px; margin-top: 8px; background: var(--gold); }
.terroir-notes span { color: var(--ink-3); font-size: 11px; line-height: 1.8; letter-spacing: .02em; }

.field-note {
  position: relative;
  margin-top: 0;
  padding: 16px 18px 16px;
  border: 1px solid var(--line);
  border-left: 3px solid var(--gold);
  background:
    linear-gradient(180deg, rgba(255, 253, 246, .7), rgba(241, 230, 203, .55)),
    var(--paper);
  box-shadow: var(--shadow-soft);
}
.field-note::after {
  content: "稻事"; position: absolute; top: -16px; right: 8px;
  color: rgba(166, 51, 31, .72); font-family: var(--serif); font-size: 10px;
  padding: 3px 4px; transform: rotate(-4deg);
  border: 1px solid rgba(166, 51, 31, .55);
  background: var(--paper-warm);
}
.field-note-head { display: flex; justify-content: space-between; gap: 12px; color: var(--gold-ink); font-size: 10px; letter-spacing: .14em; }
.field-note h3 { margin: 9px 0 6px; color: var(--ink); font-family: var(--serif); font-weight: 700; font-size: 16px; line-height: 1.5; letter-spacing: .01em; }
.field-note p { margin: 0 0 6px; color: var(--ink-3); font-size: 12.5px; line-height: 1.8; }
.field-note a { display: inline-flex; min-height: 38px; align-items: center; gap: 14px; color: var(--ink); font-size: 12px; transition: color var(--dur-fast); }
.field-note a:hover { color: var(--green-deep); }
/* 节气条：纸卡里的一段时间刻度 */
.season-brief {
  margin: 10px 0 2px; padding-top: 10px;
  border-top: 1px dashed rgba(33, 31, 25, .22);
}
.season-row { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; }
.season-name { font-family: var(--callig); font-size: 21px; line-height: 1.2; color: var(--ink); letter-spacing: .08em; }
.season-note { font-family: var(--serif); font-size: 12px; color: var(--ink-3); line-height: 1.75; }
.season-brief .season-next { margin: 6px 0 0; color: var(--muted); font-size: 11px; letter-spacing: .06em; }
.season-brief .season-next b { color: var(--cinnabar); font-family: var(--mono); font-size: 14px; }
.season-acts { display: flex; gap: 16px; flex-wrap: wrap; margin-top: 2px; }
.season-acts a { min-height: 34px; color: var(--ink); font-size: 12px; }
.season-acts a:hover { color: var(--cinnabar); }

.origin-collage {
  position: relative;
  display: grid; grid-template-columns: 1.58fr 1fr;
  gap: clamp(8px, 1vw, 14px);
  margin-top: clamp(10px, 1.3vw, 18px);
  margin-left: clamp(-40px, -2.4vw, -16px);
  /* 图组给一个固定高度：四帧仍是一张拼贴，但不再按 4:3 撑满一屏 */
  height: clamp(186px, 24vh, 246px);
}
.origin-main, .origin-side { position: relative; margin: 0; overflow: hidden; box-shadow: var(--shadow-soft); height: 100%; }
.origin-side { height: calc(100% - 14px); margin-top: 14px; }
.origin-main img, .origin-side img { width: 100%; height: 100%; object-fit: cover; }
/* 第三块小画：卵石形纸片，压在主图右下，避开两张图的题注 */
.origin-corner {
  position: absolute; left: 39%; bottom: clamp(-22px, -1.6vw, -10px); z-index: 3;
  width: min(158px, 17%);
  margin: 0; overflow: hidden;
  border: 5px solid var(--paper-warm);
  box-shadow: 0 18px 32px -20px rgba(33, 31, 25, .6);
}
/* 第四张：横条出血照，压在主图左下，收住最左的空处 */
.origin-slip {
  position: absolute; left: clamp(-24px, -1.4vw, -8px); bottom: clamp(-28px, -2vw, -14px); z-index: 4;
  width: min(228px, 27%);
  margin: 0; overflow: hidden;
  border: 5px solid var(--paper-warm);
  box-shadow: 0 18px 32px -20px rgba(33, 31, 25, .6);
}
.origin-slip img { aspect-ratio: 3 / 1.55; }
.origin-slip figcaption {
  position: absolute; left: 8px; bottom: 8px;
  padding: 4px 7px;
  background: rgba(23, 22, 16, .82);
  color: var(--paper-warm);
  font-size: 9px; letter-spacing: .08em;
}
.origin-slip figcaption span { color: var(--gold-soft); letter-spacing: .16em; }
/* 第三块小画压在两张图之间：宽度与位移在上面那条规则里统一，这里只管图与题注 */
.origin-corner img { aspect-ratio: 4 / 3.4; }
.origin-corner figcaption {
  position: absolute; left: 8px; bottom: 8px;
  padding: 4px 7px;
  background: rgba(23, 22, 16, .82);
  color: var(--paper-warm);
  font-size: 9px; letter-spacing: .08em;
}
.origin-corner figcaption span { color: var(--gold-soft); letter-spacing: .16em; }
.origin-collage img { width: 100%; height: 100%; object-fit: cover; filter: grayscale(.35) sepia(.1) saturate(.82) contrast(1.02); transition: transform 6s var(--ease-out), filter 6s; }
.origin-collage figure:hover img { transform: scale(1.05); filter: grayscale(.18) saturate(1); }
.origin-main figcaption, .origin-side figcaption {
  position: absolute;
  display: flex; gap: 10px; align-items: baseline;
  padding: 6px 10px;
  background: rgba(23, 22, 16, .82);
  color: var(--paper-warm);
  font-size: 10px; letter-spacing: .08em;
}
/* 主图题注走右上角，给左下的横条图让位 */
.origin-main figcaption { right: 14px; top: 12px; }
.origin-side figcaption { left: 14px; bottom: 12px; }
.origin-collage figcaption em { font-style: normal; opacity: .55; margin-left: 6px; }
/* 图版索引：收住图组下方那一截空 */
.origin-index {
  margin: clamp(10px, 1.2vw, 16px) 0 0;
  padding-top: 9px;
  border-top: 1px solid var(--line-strong);
  display: flex; flex-wrap: wrap; align-items: baseline; gap: 10px;
  color: var(--ink-3); font-size: 10.5px; letter-spacing: .08em;
}
.origin-index span { color: var(--gold-ink); letter-spacing: .2em; }
.origin-index em { margin-left: auto; font-style: normal; color: var(--ink-mute); }
.origin-collage figcaption span { color: var(--gold-soft); letter-spacing: .2em; }
.origin-stamp {
  position: absolute; right: -6px; top: -36px; z-index: 2;
  padding: 12px 11px;
  border: 1.5px solid var(--cinnabar-deep);
  color: var(--cinnabar-deep);
  background: var(--paper);
  font-family: var(--serif); font-weight: 900; font-size: 13px; line-height: 1.5; letter-spacing: .18em;
  text-align: center;
  transform: rotate(6deg);
  box-shadow: inset 0 0 0 1.5px var(--paper), inset 0 0 0 3px var(--cinnabar-deep), var(--shadow-soft);
  animation: stamp-fall .42s var(--ease-out) both;
}
.origin-stamp b { font-weight: 400; font-size: 10px; letter-spacing: .1em; color: rgba(166, 51, 31, .7); }

/* ---------- 02 生长：纸段 ---------- */
.growth {
  position: relative;
  padding-block: var(--section-space);
  color: var(--ink);
  /* 去掉顶部那层大半径径向晕：在纯纸上会显出可见圆盘边界，压住标题；
     改用 .growth::before 的两团卷角气晕，缓慢漂移又有呼吸 */
  background: linear-gradient(180deg, var(--paper), var(--paper-warm) 52%, var(--paper));
  border-block: 1px solid var(--line);
  overflow: hidden;
}
/* 卷内气韵：田青与赭金两道斜向气带，缓慢来去（线性渐变，无圆心） */
.growth::before {
  content: "";
  position: absolute; inset: -2%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(112deg,
      rgba(91, 115, 83, .075) 0%,
      rgba(91, 115, 83, .025) 24%,
      transparent 44%,
      transparent 58%,
      rgba(154, 118, 53, .03) 78%,
      rgba(154, 118, 53, .075) 100%);
  animation: aura-drift 27s ease-in-out infinite alternate-reverse;
}
.growth-ridge {
  position: absolute; left: 0; right: 0; top: 0; height: 96px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='900' height='96' viewBox='0 0 900 96' preserveAspectRatio='none'%3E%3Cpath d='M0 96 L0 70 L64 44 L120 64 L182 30 L248 62 L312 24 L378 56 L442 36 L508 66 L566 28 L630 56 L696 22 L760 54 L824 34 L874 58 L900 44 L900 96 Z' fill='rgba(33,31,25,0.05)'/%3E%3C/svg%3E");
  background-size: 100% 100%;
  pointer-events: none;
}
.growth::after {
  content: "生"; position: absolute; right: -20px; bottom: -60px;
  font-family: var(--callig); font-size: 240px; line-height: 1;
  color: rgba(33, 31, 25, .05);
  pointer-events: none;
}
.growth-heading { margin-bottom: clamp(10px, 1.3vw, 16px); }
.growth-heading h2 {
  margin: 0; font-weight: 400;
  font-size: clamp(31px, 3.6vw, 50px);
  line-height: 1.12; letter-spacing: .03em;
  color: var(--ink-strong);
}
.growth-heading p { margin: 8px 0 0; max-width: 520px; color: var(--ink-3); font-size: 12.5px; }

.stage-tabs {
  display: grid; grid-template-columns: repeat(5, 1fr);
  border: 1px solid var(--line-strong);
  background: rgba(33, 31, 25, .03);
}
.stage-tabs button {
  position: relative;
  display: flex; align-items: center; justify-content: center; gap: 10px;
  min-height: 42px; padding: 0 12px;
  border: 0; background: transparent;
  color: var(--ink-3);
  font-family: var(--sans); font-size: 13px; letter-spacing: .1em;
  cursor: pointer;
  transition: color var(--dur-fast), background var(--dur-fast);
}
.stage-tabs button + button { border-left: 1px solid var(--line); }
.stage-tabs button::after {
  content: ""; position: absolute; left: 14px; right: 14px; bottom: 0;
  height: 2px; background: linear-gradient(90deg, var(--cinnabar), var(--gold));
  transform: scaleX(0); transform-origin: left;
  transition: transform var(--dur-base) var(--ease-brush);
}
.stage-tabs button:hover { color: var(--ink); background: rgba(33, 31, 25, .05); }
.stage-tabs button.active { color: var(--gold); font-weight: 600; }
.stage-tabs button.active::after { transform: scaleX(1); }

.stage-panel {
  display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.14fr);
  gap: clamp(24px, 3vw, 56px);
  margin-top: clamp(14px, 1.8vw, 20px);
  align-items: stretch;
}
.stage-copy { animation: ink-fade-up .5s var(--ease-out) both; }
.stage-day { color: var(--gold); font-size: 12px; font-weight: 600; letter-spacing: .18em; }
.stage-copy h3 { margin: 10px 0 10px; font-weight: 400; font-size: clamp(22px, 2.2vw, 34px); line-height: 1.32; color: var(--ink-strong); }
.stage-copy p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 13px; line-height: 1.8; }
.stage-copy dl { display: grid; gap: 4px; margin: 12px 0 0; }
.stage-copy dl div { display: flex; gap: 14px; padding: 7px 0 0; border-top: 1px dashed var(--line-strong); }
.stage-copy dt { flex: none; width: 76px; color: var(--gold); font-size: 10px; letter-spacing: .12em; }
.stage-copy dd { margin: 0; color: var(--ink); font-size: 12.5px; }
.stage-controls { display: flex; align-items: center; gap: 18px; margin-top: 12px; }

/* 这一段的农事：三条素排，补住文案区下方的空档 */
.stage-works {
  margin: 12px 0 0; padding: 10px 0 0;
  border-top: 1px dashed var(--line-strong);
  list-style: none;
  display: flex; flex-direction: column; gap: 3px;
}
.stage-works li {
  display: grid; grid-template-columns: 44px 1fr;
  gap: 12px; align-items: baseline;
  color: var(--ink-3); font-family: var(--serif); font-size: 12.5px; line-height: 1.5;
}
.stage-works .mono { color: var(--green); font-size: 10px; letter-spacing: .16em; }
.stage-controls button {
  width: 40px; height: 40px;
  border: 1px solid var(--line-strong); border-radius: 50%;
  background: transparent; color: var(--ink);
  cursor: pointer; font-size: 16px;
  transition: background-color var(--dur-fast), border-color var(--dur-fast), color var(--dur-fast);
}
.stage-controls button:hover { border-color: var(--ink); background: rgba(33, 31, 25, .06); }
.stage-controls span { color: var(--muted); font-size: 11px; }

/* 图版按固定比例裁切：图片自身的长宽比不再决定整块面板的高度 */
.stage-media { position: relative; margin: 0; aspect-ratio: 16 / 9; max-height: 36vh; overflow: hidden; box-shadow: var(--shadow-soft); border: 1px solid var(--line); }
.stage-media img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; filter: grayscale(.42) sepia(.1) saturate(.78) brightness(.92); }
.stage-wash { position: absolute; inset: 0; pointer-events: none; background: linear-gradient(180deg, rgba(23, 22, 16, .2), transparent 40%, rgba(23, 22, 16, .5)); }
.stage-media figcaption { position: absolute; right: 16px; bottom: 14px; z-index: 2; padding: 5px 9px; background: rgba(23, 22, 16, .82); color: rgba(250, 246, 234, .85); font-size: 9px; letter-spacing: .14em; }
.stage-image-enter-active, .stage-image-leave-active { transition: opacity .46s var(--ease-out), filter .46s, transform .46s; }
.stage-image-enter-from { opacity: 0; filter: blur(12px); transform: scale(1.03); }
.stage-image-leave-to { opacity: 0; filter: blur(6px); }

/* 120 天刻度：把五个农时串成一条时间尺 */
.stage-scale {
  display: grid; grid-template-columns: repeat(5, 1fr);
  gap: clamp(8px, 1.2vw, 18px);
  margin-top: clamp(10px, 1.2vw, 16px);
  color: var(--ink-3);
  font-size: 11px; letter-spacing: .12em;
}
.stage-scale span { display: flex; align-items: center; gap: 9px; }
.stage-scale i {
  flex: 1; height: 1px; background: var(--line-strong);
  transition: background var(--dur-fast);
}
.stage-scale b { flex: none; font-weight: 400; }
.stage-scale span.on { color: var(--gold); }
.stage-scale span.on i { background: var(--cinnabar); }

/* 对读表：自家米放回同类里，数字才有参照（米质三则并在这里） */
.stage-compare { margin-top: clamp(12px, 1.4vw, 18px); }
.compare-head { display: flex; align-items: baseline; justify-content: space-between; gap: 16px; flex-wrap: wrap; margin-bottom: 4px; }
.compare-head p { margin: 0; color: var(--gold-ink); font-size: 9.5px; letter-spacing: .18em; }
.compare-head .compare-legend { color: var(--muted); letter-spacing: .06em; }
.compare-grid { border-top: 1px solid var(--line); }
.compare-row {
  display: grid; grid-template-columns: 96px minmax(0, 1.16fr) minmax(0, 1fr);
  gap: clamp(10px, 1.6vw, 26px);
  align-items: baseline;
  padding: 4px 0;
  border-bottom: 1px solid var(--line);
  color: var(--ink-3);
  font-size: 11px; line-height: 1.6; letter-spacing: .02em;
}
.compare-row span:first-child { color: var(--muted); letter-spacing: .14em; }
.compare-row span:nth-child(2) { color: var(--ink); }
/* 从化这一列用稻青压一道竖线，视线一眼落在自己这一行 */
.compare-row span:nth-child(2) { position: relative; padding-left: 14px; }
.compare-row span:nth-child(2)::before {
  content: ""; position: absolute; left: 0; top: .2em; bottom: .2em;
  width: 1px; background: var(--green); opacity: .45;
}
.compare-row-head { color: var(--muted); font-size: 9.5px; letter-spacing: .16em; padding-bottom: 8px; }
.compare-row-head span:nth-child(2) { color: var(--green); }
.compare-row-head span:nth-child(2)::before { opacity: 1; }

/* ---------- 04 出发：纸段 ---------- */
.explore {
  position: relative;
  padding-block: var(--section-space);
  color: var(--ink);
  background:
    linear-gradient(180deg, transparent 30%, rgba(33, 31, 25, .025) 100%),
    linear-gradient(180deg, var(--paper), var(--paper-warm) 50%, var(--paper));
  border-block: 1px solid var(--line);
  overflow: hidden;
}
/* 卷内气韵：与 02 卷镜像成对，一道斜向气带穿过卷面 */
.explore::before {
  content: "";
  position: absolute; inset: -2%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(248deg,
      rgba(74, 98, 107, .07) 0%,
      rgba(74, 98, 107, .022) 24%,
      transparent 44%,
      transparent 58%,
      rgba(91, 115, 83, .028) 78%,
      rgba(91, 115, 83, .07) 100%);
  animation: aura-drift 29s ease-in-out infinite alternate;
}
/* 左：画心（标题 + 预览图）｜右：六条入口目录 —— 图与功能区分栏，互不叠压 */
.explore .chapter-body {
  display: grid;
  grid-template-columns: minmax(0, .94fr) minmax(0, 1.06fr);
  gap: clamp(26px, 3.6vw, 72px);
  /* 两栏等高：左栏内容比右栏长，右栏目录按剩余高度均分，行距自动撑开，
     两栏底部对齐，不会在右下角留一块空白 */
  align-items: stretch;
}
.explore-sticky { position: relative; }
.explore-sticky h2 {
  margin: 0 0 10px; font-weight: 400;
  font-size: clamp(36px, 3.6vw, 60px);
  line-height: 1.1; letter-spacing: .03em;
  color: var(--ink-strong);
}
.explore-sticky p { margin: 0; color: var(--ink-3); font-size: 13px; }
.explore-preview {
  position: relative; margin: 14px 0 0;
  overflow: hidden;
  border: 1px solid var(--line-strong);
  padding: 8px;
  background: rgba(33, 31, 25, .04);
  box-shadow: var(--shadow-soft);
}
.explore-preview img { width: 100%; aspect-ratio: 16 / 9; object-fit: cover; filter: grayscale(.4) sepia(.12) saturate(.8); }
.explore-preview figcaption { position: absolute; left: 18px; bottom: 18px; padding: 4px 8px; background: rgba(23, 22, 16, .82); color: var(--paper-warm); font-size: 9px; letter-spacing: .12em; }
.preview-enter-active { transition: opacity .34s var(--ease-out), transform .34s var(--ease-out); }
.preview-leave-active { transition: opacity .16s ease; }
.preview-enter-from { opacity: 0; transform: scale(1.03); }
.preview-leave-to { opacity: 0; }
/* 换版扫光：图换的一瞬有一道纸光横过画心，眼睛才认得出“换了” */
.preview-wipe {
  position: absolute; inset: 10px; z-index: 2;
  pointer-events: none;
  background: linear-gradient(90deg, transparent 40%, rgba(253, 250, 241, .2) 50%, transparent 60%);
  animation: preview-wipe .66s var(--ease-out) both;
}
@keyframes preview-wipe {
  from { transform: translateX(-102%); opacity: .95; }
  to { transform: translateX(102%); opacity: 0; }
}

/* 预览图下的图注：把 03 段左侧下缘的空白填住 */
.explore-meta {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--line);
  display: grid; gap: 5px;
}
.explore-meta span { color: var(--gold-ink); font-size: 10px; letter-spacing: .16em; }
.explore-meta p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 12.5px; line-height: 1.8; }

/* 六帧索引：3 × 2 小图墙，补住左栏下半段空白，同时充当换图入口 */
.explore-frames {
  margin-top: 10px;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
}
.explore-frame {
  position: relative;
  padding: 0; border: 1px solid var(--line);
  background: none; cursor: pointer;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  transition: border-color var(--dur-base) var(--ease-out), transform var(--dur-base) var(--ease-out);
}
.explore-frame img {
  width: 100%; height: 100%;
  object-fit: cover;
  filter: grayscale(.55) contrast(.92) brightness(1.04);
  transition: filter var(--dur-base) var(--ease-out), transform var(--dur-base) var(--ease-out);
}
.explore-frame span {
  position: absolute; left: 6px; bottom: 5px;
  padding: 1px 5px;
  background: rgba(23, 22, 16, .78);
  color: var(--paper-warm);
  font-size: 9px; letter-spacing: .1em;
}
.explore-frame:hover img, .explore-frame.on img { filter: none; transform: scale(1.03); }
.explore-frame.on { border-color: var(--ink); }
.explore-frame.on span { background: var(--cinnabar); }
/* 图墙入场：六帧从中心向外依次翻出来，像把一叠图版摊在桌上 */
.explore-frames.gathered .explore-frame { animation: frame-in .62s var(--ease-out) both; }
.explore-frames.gathered .explore-frame:nth-child(1) { animation-delay: .04s; }
.explore-frames.gathered .explore-frame:nth-child(2) { animation-delay: .09s; }
.explore-frames.gathered .explore-frame:nth-child(3) { animation-delay: .14s; }
.explore-frames.gathered .explore-frame:nth-child(4) { animation-delay: .19s; }
.explore-frames.gathered .explore-frame:nth-child(5) { animation-delay: .24s; }
.explore-frames.gathered .explore-frame:nth-child(6) { animation-delay: .29s; }
@keyframes frame-in {
  0% { opacity: 0; transform: translateY(14px) scale(.9); }
  60% { opacity: 1; }
  100% { opacity: 1; transform: none; }
}
/* 选中的那帧抬一下，指针走过图墙时整排是有反应的 */
.explore-frame.on { transform: translateY(-3px); }

/* 三条动线：把六条小径收成三条可走的路线，接住左栏尾段的空白 */
.explore-routes { margin-top: 12px; }
.explore-routes > p {
  margin: 0 0 3px;
  padding-top: 10px;
  border-top: 1px solid var(--line);
  color: var(--gold-ink);
  font-size: 10px; letter-spacing: .16em;
}
.explore-routes ol { margin: 0; padding: 0; list-style: none; }
.explore-routes li {
  position: relative;
  display: grid; grid-template-columns: 26px minmax(0, 1fr) auto;
  gap: 12px; align-items: baseline;
  padding: 8px 0;
  border-bottom: 1px solid var(--line);
  transition: padding-left var(--dur-base) var(--ease-out);
}
.explore-routes li:hover { padding-left: 8px; }
.explore-routes li b {
  color: var(--cinnabar-deep); font-family: var(--serif); font-weight: 400; font-size: 13px;
}
.explore-routes li span { color: var(--ink); font-family: var(--serif); font-size: 12.5px; line-height: 1.8; }
.explore-routes li em { color: var(--muted); font-style: normal; font-size: 9.5px; letter-spacing: .06em; white-space: nowrap; }

.explore-index {
  display: flex; flex-direction: column;
  border-top: 2px solid var(--ink);
  border-left: 1px solid var(--line);
  padding-left: clamp(18px, 2.2vw, 40px);
}
/* 多出来的高度摊给六行，行高一致、末行与左栏图版同底 */
.explore-row { flex: 1 1 0; }
/* 列表收尾说明：与左栏图墙下缘对齐，同时把图版索引的用法说清楚 */
.explore-index-foot {
  margin: 0;
  padding: 10px 10px;
  border-bottom: 1px solid var(--line-strong);
  color: var(--muted);
  font-size: 10.5px; line-height: 1.85; letter-spacing: .02em;
}
.explore-index-foot span {
  margin-right: 8px;
  color: var(--gold-ink); font-size: 10px; letter-spacing: .16em;
}
.explore-index-head {
  margin: 0; padding: 10px 10px 2px;
  color: var(--green); font-size: 10px; letter-spacing: .22em;
}
.explore-row {
  position: relative;
  display: grid; grid-template-columns: 46px 1fr auto;
  gap: clamp(14px, 2vw, 30px);
  align-items: center;
  min-height: 82px;
  padding: 10px 10px;
  border-top: 0;
  color: var(--ink);
  transition: padding-left var(--dur-base) var(--ease-out), background var(--dur-base);
}
.explore-row + .explore-row { border-top: 1px solid var(--line-strong); }
.explore-row:last-child { border-bottom: 1px solid var(--line-strong); }
.explore-row::before {
  content: ""; position: absolute; left: 0; top: 0; bottom: 0;
  width: 3px; background: var(--ink);
  transform: scaleY(0); transform-origin: top;
  transition: transform var(--dur-base) var(--ease-out);
}
.explore-row:hover { padding-left: 24px; background: rgba(33, 31, 25, .045); }
.explore-row:hover::before { transform: scaleY(1); }
.explore-number { color: var(--muted); font-size: 12px; transition: color var(--dur-fast); }
.explore-row:hover .explore-number { color: var(--cinnabar); }
.explore-en { color: var(--muted); font-size: 9px; letter-spacing: .18em; }
.explore-auth { margin-left: 8px; color: var(--gold-ink); font-style: normal; }
.explore-row h3 {
  margin: 3px 0 4px; font-weight: 400;
  font-size: clamp(23px, 2.1vw, 32px);
  line-height: 1.2; letter-spacing: .04em;
  transition: color var(--dur-fast);
}
.explore-row:hover h3 { color: var(--green-deep); }
.explore-row p { margin: 0; max-width: 480px; color: var(--ink-3); font-size: 12px; line-height: 1.7; }
.explore-arrow { color: var(--muted); font-size: 20px; transition: transform var(--dur-base) var(--ease-out), color var(--dur-fast); }
.explore-row:hover .explore-arrow { transform: translate(5px, -5px); color: var(--cinnabar); }

/* ---------- 05 档案：浓墨一段 ---------- */
/* 整卷间错：卷首纸 → 01 墨 → 02 纸 → 03 墨 → 04 纸 → 05 墨 → 落款纸 */
.stories {
  position: relative; padding-block: var(--section-space);
  color: var(--ink);
  /* 墨段：纸底文字变量整体反相 */
  --ink: #f2ecdd;
  --ink-strong: #fffdf7;
  --ink-2: #ded4bd;
  --ink-3: rgba(250, 246, 234, .84);
  --muted: rgba(250, 246, 234, .76);
  --gold: #d9bb7f;
  --gold-ink: #ecd8a6;
  --gold-soft: #f4e6c2;
  --paper-muted: rgba(250, 246, 234, .58);
  --line: rgba(250, 246, 234, .18);
  --line-strong: rgba(250, 246, 234, .42);
  --green: #93ae84;
  --green-deep: #a9c39b;
  --ink-15: rgba(250, 246, 234, .16);
  --ink-40: rgba(250, 246, 234, .40);
  --vert-ink: rgba(250, 246, 234, .38);
  background:
    linear-gradient(112deg, rgba(250, 246, 234, .045) 0%, transparent 36%, transparent 64%, rgba(217, 187, 127, .045) 100%),
    linear-gradient(180deg, #1b1912, #17160f 50%, #1d1b14);
  border-block: 1px solid rgba(250, 246, 234, .14);
  overflow: hidden;
}
/* 卷内气韵：与 01 卷同源，节奏与方向错开，让两段墨卷不同步呼吸 */
.stories::before {
  content: "";
  position: absolute; inset: -1%;
  z-index: 0;
  pointer-events: none;
  background:
    linear-gradient(248deg,
      rgba(250, 246, 234, .09) 0%,
      rgba(250, 246, 234, .028) 24%,
      transparent 44%,
      transparent 58%,
      rgba(147, 174, 132, .035) 78%,
      rgba(147, 174, 132, .072) 100%);
  animation: aura-drift 21s ease-in-out infinite alternate-reverse;
}
/* 顶部山脊与「档」水印：与 02 那次镜像成对，两段纸章各有一道过渡 */
.stories-ridge {
  position: absolute; left: 0; right: 0; top: 0; height: 96px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='900' height='96' viewBox='0 0 900 96' preserveAspectRatio='none'%3E%3Cpath d='M0 96 L0 70 L64 44 L120 64 L182 30 L248 62 L312 24 L378 56 L442 36 L508 66 L566 28 L630 56 L696 22 L760 54 L824 34 L874 58 L900 44 L900 96 Z' fill='rgba(250,246,234,0.05)'/%3E%3C/svg%3E");
  background-size: 100% 100%;
  transform: scaleX(-1);
  pointer-events: none;
}
.stories::after {
  content: "档"; position: absolute; right: -20px; bottom: -60px;
  font-family: var(--callig); font-size: 240px; line-height: 1;
  color: rgba(250, 246, 234, .04);
  pointer-events: none;
}
/* 头条那张大卡是一张白纸压在墨章上：卡内文字变量还原成墨色 */
.stories .lead-story {
  --ink: #211f19;
  --ink-strong: #0d0c0a;
  --ink-2: #2a261f;
  --ink-3: #3c362a;
  --muted: #443e30;
  --gold-ink: #55401a;
  --paper-muted: #4c4638;
  --line: rgba(33, 31, 25, .14);
  --line-strong: rgba(33, 31, 25, .32);
  background: linear-gradient(180deg, var(--paper-warm), var(--paper));
  color: var(--ink);
  box-shadow: 0 24px 50px -34px rgba(0, 0, 0, .9);
}
/* 筛选条、列表在浓墨底上：给一层极淡的纸色底，避免控件看不见 */
.stories .archive-filter { background: rgba(250, 246, 234, .05); }
.stories .archive-filter select option { background: #1b1912; color: #f2ecdd; }
.stories .archive-filter button { background: var(--ink-strong); color: #17160f; }
.stories .archive-filter button:hover { background: var(--green-deep); color: #14130d; }
.stories .story-row:hover { background: rgba(250, 246, 234, .055); }
.stories .archive-empty button:hover { color: #17160f; }
.stories .archive-pagination button:hover:not(:disabled) { color: #17160f; }

.stories-heading { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; flex-wrap: wrap; margin-bottom: clamp(12px, 1.4vw, 18px); }
.stories-heading h2 { margin: 0; font-weight: 400; font-size: clamp(42px, 5vw, 80px); line-height: 1; letter-spacing: .03em; color: var(--ink-strong); }
.stories-heading p { margin: 0 0 8px; color: var(--ink-3); font-size: 13px; }

/* 台账条：三枚计数 + 可点栏目索引，填住抬头与检索框之间的空档 */
.archive-tally {
  display: flex; align-items: center; flex-wrap: wrap;
  gap: 8px 22px;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(250, 246, 234, .16);
}
.archive-tally > span { color: rgba(250, 246, 234, .56); font-size: 10px; letter-spacing: .14em; }
.archive-tally > span b { color: var(--ink-strong); font-family: var(--callig); font-size: 17px; font-weight: 400; letter-spacing: 0; margin-right: 3px; }
.archive-chips { display: flex; flex-wrap: wrap; gap: 6px; margin: 0 0 0 auto; padding: 0; list-style: none; }
.archive-chips button {
  padding: 4px 10px;
  border: 1px solid rgba(250, 246, 234, .2);
  background: rgba(250, 246, 234, .05);
  color: rgba(250, 246, 234, .72);
  font-family: var(--serif); font-size: 12px;
  cursor: pointer;
  transition: background var(--dur-base), color var(--dur-base), border-color var(--dur-base);
}
.archive-chips button:hover { background: rgba(250, 246, 234, .12); color: var(--ink-strong); }
.archive-chips button.on { background: var(--ink-strong); border-color: var(--ink-strong); color: #17160f; }

.archive-filter {
  display: grid; grid-template-columns: 190px 1fr auto;
  margin-bottom: 16px;
  border: 1px solid var(--line-strong);
  background: var(--paper-warm);
  overflow: hidden;
}
.archive-filter label { border-right: 1px solid var(--line); }
.archive-filter select, .archive-filter input {
  width: 100%; min-height: 48px; padding: 0 16px;
  border: 0; outline: 0; background: transparent;
  color: var(--ink); font-family: var(--sans); font-size: 13px;
}
.archive-filter select {
  appearance: none;
  background-image: linear-gradient(45deg, transparent 50%, var(--ink-3) 50%), linear-gradient(135deg, var(--ink-3) 50%, transparent 50%);
  background-position: calc(100% - 22px) 21px, calc(100% - 16px) 21px;
  background-size: 6px 6px; background-repeat: no-repeat;
}
.archive-filter select option { background: var(--paper); color: var(--ink); }
.archive-filter input::placeholder { color: var(--paper-muted); }
.archive-filter select:focus-visible, .archive-filter input:focus-visible { box-shadow: inset 0 -2px 0 var(--ink); }
.archive-filter button {
  min-width: 170px; border: 0;
  background: var(--ink); color: var(--paper-warm);
  font-size: 12px; letter-spacing: .1em; cursor: pointer;
  transition: background var(--dur-fast);
}
.archive-filter button:hover { background: var(--green-deep); }
.archive-notice { margin: 0 0 18px; padding: 10px 14px; border-left: 3px solid var(--gold); color: var(--gold-ink); font-size: 11px; letter-spacing: .06em; }
.archive-loading { padding: 70px 0; text-align: center; }
.loading-line { display: block; width: min(420px, 70%); height: 1.5px; margin: 14px auto; background: linear-gradient(90deg, transparent, var(--ink-40), transparent); animation: loading-sweep 1.5s ease-in-out infinite; }
.loading-line:nth-child(2) { animation-delay: .18s; width: min(320px, 58%); }
.loading-line:nth-child(3) { animation-delay: .36s; width: min(240px, 46%); }
@keyframes loading-sweep { 0% { opacity: .15; transform: scaleX(.4); } 50% { opacity: 1; transform: scaleX(1); } 100% { opacity: .15; transform: scaleX(.4); } }
.archive-loading p { color: var(--muted); font-size: 11px; letter-spacing: .14em; }

.lead-story {
  display: grid; grid-template-columns: 1.05fr 1fr;
  height: clamp(226px, 26vh, 286px);
  overflow: hidden;
}
.lead-story figure { position: relative; margin: 0; overflow: hidden; }
.lead-story img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; filter: grayscale(.38) sepia(.1) saturate(.82); transition: transform 6s var(--ease-out), filter 6s; }
.lead-story:hover img { transform: scale(1.04); filter: grayscale(.2) saturate(1); }
.lead-story figcaption {
  position: absolute; left: 16px; top: 16px; z-index: 2;
  padding: 5px 10px;
  border: 1px solid rgba(166, 51, 31, .6);
  background: rgba(23, 22, 16, .82);
  color: var(--cinnabar-soft);
  font-size: 9px; letter-spacing: .14em;
}
.lead-story-copy { display: flex; flex-direction: column; padding: clamp(16px, 2vw, 28px); }
.story-category { color: var(--gold-ink); font-size: 10px; letter-spacing: .18em; }
.lead-story h3 { margin: 12px 0 8px; font-weight: 400; font-size: clamp(22px, 2.2vw, 34px); line-height: 1.3; letter-spacing: .03em; color: var(--ink); }
.lead-story-copy p { margin: 0; color: var(--ink-3); font-family: var(--serif); font-size: 13px; line-height: 1.85; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.story-meta { display: flex; gap: 18px; flex-wrap: wrap; margin-top: 12px; color: var(--muted); font-size: 10px; letter-spacing: .08em; }
.read-story {
  display: flex; justify-content: space-between; align-items: center;
  min-height: 44px; margin-top: auto; padding-top: 12px;
  border-top: 1px solid var(--line);
  color: var(--ink); font-size: 13px; letter-spacing: .1em;
}
.read-story b { font-size: 22px; font-weight: 400; color: var(--cinnabar); transition: transform var(--dur-base) var(--ease-out); }
.lead-story:hover .read-story b { transform: translate(5px, -5px); }

.story-list { display: flex; flex-direction: column; margin-top: 8px; }
.story-row {
  position: relative;
  display: grid; grid-template-columns: 46px 124px 1fr auto auto;
  gap: clamp(14px, 1.8vw, 28px);
  align-items: center;
  min-height: 64px; padding: 9px 10px;
  border-bottom: 1px solid var(--line);
  color: var(--ink);
  transition: padding-left var(--dur-base) var(--ease-out), background var(--dur-base);
}
.story-row::before {
  content: ""; position: absolute; left: 0; top: 0; bottom: 0;
  width: 2px; background: var(--cinnabar);
  transform: scaleY(0); transform-origin: top;
  transition: transform var(--dur-base) var(--ease-out);
}
.story-row:hover { padding-left: 22px; background: rgba(33, 31, 25, .03); }
.story-row:hover::before { transform: scaleY(1); }
.story-index { color: var(--paper-muted); font-size: 12px; }
.story-row .story-category { color: var(--gold-ink); }
.story-row h3 { margin: 0 0 4px; font-family: var(--display); font-weight: 400; font-size: 18px; line-height: 1.4; letter-spacing: .02em; transition: color var(--dur-fast); }
.story-row:hover h3 { color: var(--green-deep); }
.story-row p { margin: 0; max-width: 560px; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 1; -webkit-box-orient: vertical; color: var(--ink-3); font-size: 12px; }
.story-views { color: var(--paper-muted); font-size: 10px; letter-spacing: .06em; }
.story-arrow { color: var(--paper-muted); font-size: 19px; transition: transform var(--dur-base) var(--ease-out), color var(--dur-fast); }
.story-row:hover .story-arrow { transform: translate(4px, -4px); color: var(--cinnabar); }

.archive-empty { padding: 74px 0; text-align: center; border: 1px dashed var(--line-strong); }
.archive-empty > span { color: var(--gold-ink); font-size: 11px; letter-spacing: .14em; }
.archive-empty h3 { margin: 12px 0 22px; font-weight: 400; font-size: 28px; color: var(--ink); }
.archive-empty button { min-height: 48px; padding: 0 22px; border: 1px solid var(--ink); background: transparent; color: var(--ink); font-size: 12px; letter-spacing: .08em; cursor: pointer; transition: background-color var(--dur-fast), border-color var(--dur-fast), color var(--dur-fast); }
.archive-empty button:hover { background: var(--ink); color: var(--paper-warm); }

.archive-pagination { display: flex; align-items: center; justify-content: center; gap: 22px; margin-top: 18px; }
.archive-pagination button { min-height: 40px; padding: 0 16px; border: 1px solid var(--line-strong); background: transparent; color: var(--ink); font-size: 12px; cursor: pointer; transition: background-color var(--dur-fast), border-color var(--dur-fast), color var(--dur-fast); }
.archive-pagination button:hover:not(:disabled) { border-color: var(--ink); background: var(--ink); color: var(--paper-warm); }
.archive-pagination button:disabled { opacity: .3; cursor: not-allowed; }
.archive-pagination span { color: var(--muted); font-size: 11px; }

/* ---------- 一卷一屏 ----------
   五卷都按视口高排版：滚一屏正好读一卷，读完再翻下一页。
   段内改成 flex 居中，内容比一屏短时上下留白均分，不再往下堆空白；
   窄屏或内容确实超长时允许继续变高，不裁切。 */
.manifesto, .growth, .chronicle, .explore, .stories {
  --screen-pad: clamp(32px, 4.4vh, 52px);
  display: flex;
  align-items: center;
  min-height: 100vh;
  min-height: 100svh;
  padding-block: var(--screen-pad);
}
/* 03 的正文撑满一屏：节气卷压到段尾，与左栏卷脊同时收口 */
.chronicle .chapter-grid { min-height: calc(100svh - 2 * var(--screen-pad)); }
.manifesto > .section-shell,
.growth > .section-shell,
.chronicle > .section-shell,
.explore > .section-shell,
.stories > .section-shell,
.manifesto > .chapter-grid { width: 100%; }

/* ---------- 卷尾 ---------- */
.closing {
  position: relative;
  min-height: 520px;
  display: flex; flex-direction: column; justify-content: center; align-items: center;
  padding: 80px var(--page-pad);
  background: linear-gradient(180deg, transparent 40%, rgba(91, 115, 83, .05) 100%);
  text-align: center;
  overflow: hidden;
}
/* 卷尾同样给一层缓慢气韵，让落款段不是一块静态纸 */
.closing::before {
  content: "";
  position: absolute; inset: -2%;
  pointer-events: none;
  background:
    linear-gradient(112deg,
      rgba(91, 115, 83, .07) 0%,
      transparent 40%,
      transparent 60%,
      rgba(154, 118, 53, .06) 100%);
  animation: aura-drift 28s ease-in-out infinite alternate;
}
.closing p, .closing h2, .closing-actions { position: relative; z-index: 1; }
.closing-mark { position: absolute; top: 34px; color: var(--cinnabar); font-size: 50px; opacity: .85; }
.closing p { margin: 0; color: var(--muted); font-size: 12px; letter-spacing: .1em; }
.closing h2 {
  margin: 22px 0 0;
  font-weight: 400;
  font-size: clamp(50px, 7vw, 116px);
  line-height: 1.14; letter-spacing: .04em;
  color: var(--ink-strong);
}
.closing-actions { display: flex; gap: 40px; flex-wrap: wrap; justify-content: center; margin-top: 50px; }
.closing-actions a {
  display: inline-flex; align-items: center; gap: 22px;
  min-height: 48px;
  border-bottom: 1px solid var(--ink-40);
  color: var(--ink-2); font-size: 13px; letter-spacing: .06em;
  transition: gap var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.closing-actions a:hover { gap: 32px; color: var(--green-deep); border-color: var(--green); }
.closing-seal {
  position: absolute;
  right: clamp(22px, 7vw, 120px); bottom: clamp(40px, 9vh, 110px);
  writing-mode: vertical-rl;
  padding: 8px 6px;
  border: 1.5px solid rgba(166, 51, 31, .55);
  color: rgba(166, 51, 31, .75);
  font-family: var(--serif); font-weight: 900; font-size: 15px; line-height: 1.5; letter-spacing: .2em;
  transform: rotate(3deg);
  opacity: .8;
}

/* ---------- 超大书法底字 ---------- */
#terroir { position: relative; overflow: hidden; }
#terroir::after {
  content: "田";
  position: absolute; right: -28px; top: 26px;
  font-family: var(--callig);
  font-size: 190px; line-height: 1;
  color: rgba(250, 246, 234, .05);
  pointer-events: none; z-index: 0;
}
#terroir > .section-shell { position: relative; z-index: 1; }

/* ---------- 卷内气韵（01/02/04/05 四卷共用） ----------
   四卷背景是不透明实心，App.vue 那层固定山水（日轮/云/稻浪/雾/墨点）
   被整块遮住，卷内只剩一次性入场动画。这里给每卷补一层自带的缓慢漂移，
   让卷在静止时也有“气在走”。只用 transform/opacity，走合成层，不重绘。 */
@keyframes aura-drift {
  0% { transform: translate3d(-1.8%, 1.2%, 0) scale(1); opacity: .78; }
  50% { opacity: 1; }
  100% { transform: translate3d(1.8%, -1.4%, 0) scale(1.07); opacity: .88; }
}
/* 气韵是定位伪元素，默认绘制在正文之上；把卷内两块正文提到 1 层 */
.manifesto .chapter-head, .manifesto .chapter-body,
.growth .chapter-head, .growth .chapter-body,
.explore .chapter-head, .explore .chapter-body,
.stories .chapter-head, .stories .chapter-body { position: relative; z-index: 1; }
@media (prefers-reduced-motion: reduce) {
  .hero-enter { animation: none; opacity: 1; }
  .intro-replay { animation: none; }
  .intro-replay::after { display: none; }
  .ir-ring { animation: none; }
  .intro-replay:hover .ir-glyph { transform: none; }
  .ticker-track { animation: none; transform: none; flex-wrap: wrap; width: 100%; }
  .ticker-segment { white-space: normal; }
  .ticker-segment:nth-child(2) { display: none; }
  .manifesto::before, .growth::before, .explore::before, .stories::before { animation: none; }
  /* 卷脊、图墙、换版扫光一律不跑，直接给终态 */
  .chapter-head.gathered .spine-kicker,
  .chapter-head.gathered .spine-list li,
  .chapter-head.gathered .spine-foot,
  .chapter-head.gathered .spine-seal,
  .explore-frames.gathered .explore-frame { animation: none; }
  .preview-wipe { display: none; }
  .explore-frame.on { transform: none; }
}

/* ---------- 响应式 ---------- */
/* 轨道显示的宽度段里，左侧给固定轨道留净空（轨道右缘约 66px，留 ~26px 呼吸位） */
@media (min-width: 1241px) {
  .ink-scroll { --page-pad: clamp(92px, 7vw, 116px); }
}
@media (max-width: 1240px) {
  .chapter-rail { display: none; }
}
@media (max-width: 1100px) {
  .hero { min-height: auto; padding-top: 46px; }
  .hero-scroll { grid-template-columns: 1fr; gap: 42px; padding: 26px 0; }
  .hero-media { max-width: 620px; }
  .chapter-grid { grid-template-columns: 1fr; }
  .chapter-head { position: static; display: flex; flex-direction: row; align-items: baseline; gap: 16px; flex-wrap: wrap; border-top: 0; padding-top: 0; }
  /* 单列排版下章节栏改为横排，卷脊不再需要 */
  .chapter-spine { display: none; }
  .chapter-index { font-size: 52px; }
  .chapter-label { margin-top: 0; }
  .chapter-note { margin-top: 0; max-width: none; }
  .explore-sticky { position: static; }
  .explore .chapter-body { gap: 30px; }
  .explore-preview { margin-top: 16px; }
  .explore-preview img { max-height: 34vh; }
  .origin-collage { margin-left: 0; grid-template-columns: 1.4fr 1fr; gap: 10px; }
  .origin-corner { left: 34%; width: min(168px, 26%); }
  .origin-slip { width: min(220px, 34%); }
  .stage-panel { gap: 24px; }
  .stage-media { aspect-ratio: 16 / 10; max-height: 34vh; }
  .explore-routes li { grid-template-columns: 22px minmax(0, 1fr); }
  .explore-routes li em { display: none; }
  .lead-story { grid-template-columns: 1fr 1fr; }
}
@media (max-width: 760px) {
  .hero-title { font-size: clamp(62px, 18vw, 104px); }
  /* 窄屏：按钮收成紧凑胶囊，英文副标省掉，别和题字抢地方 */
  .intro-replay { gap: 9px; padding: 6px 15px 6px 6px; top: 8px; }
  .ir-dial { width: 34px; height: 34px; }
  .ir-glyph { font-size: 15px; }
  .ir-label b { font-size: 14px; letter-spacing: .1em; }
  .ir-label i { display: none; }
  .line-two { margin-left: 12px; }
  .manifesto-grid { grid-template-columns: 1fr; }
  .stage-tabs button { padding: 0 6px; font-size: 11px; gap: 6px; }
  .archive-filter { grid-template-columns: 1fr; }
  .archive-filter label { border-right: 0; border-bottom: 1px solid var(--line); }
  .archive-filter button { min-height: 54px; }
  .story-row { grid-template-columns: 40px 1fr auto; }
  .story-row .story-category { display: none; }
  .story-row p { display: none; }
  .chapter-vert { display: none; }
  .stage-panel { grid-template-columns: 1fr; }
  .stage-media { aspect-ratio: 16 / 9; max-height: none; }
  .explore .chapter-body { grid-template-columns: 1fr; gap: 28px; }
  .explore-index { border-left: 0; padding-left: 0; }
  .explore-preview img { max-height: none; }
  .lead-story { grid-template-columns: 1fr; height: auto; }
  .lead-story figure { aspect-ratio: 16 / 9; }
  #terroir::after { font-size: 90px; right: -10px; top: 8px; }
  .growth::after { font-size: 150px; right: -18px; bottom: -30px; }
  .hero-seal { width: 62px; height: 62px; font-size: 20px; right: -10px; top: -14px; }
  .closing-seal { display: none; }
}
@media (max-width: 560px) {
  .ink-scroll { --page-pad: 20px; --section-space: 64px; }
  .origin-collage { grid-template-columns: 1fr; gap: 14px; }
  .origin-side { margin-top: 0; }
  .origin-main img, .origin-side img { aspect-ratio: 4 / 3; }
  .origin-corner { left: 40%; width: min(148px, 44%); bottom: -12px; }
  .origin-slip { width: min(176px, 46%); bottom: -14px; }
  .hero { padding-top: 38px; }
  .hero-coordinate { gap: 14px; }
  .ticker-segment { font-size: 10px; }
  .stage-tabs button span { display: none; }
  .closing-actions { flex-direction: column; gap: 16px; }
  .hero-folio { display: none; }
}
</style>
