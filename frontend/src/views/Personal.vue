<template>
  <div class="page-container personal-page paper-page" v-fit>
    <ChapterRail no="06" title="归仓" />
    <SceneBackdrop variant="barn" />

    <PageBar kicker="PERSONAL ARCHIVE · 个人主页" title="我的田野档案" mark="我"
      :note="isAdmin ? '管理员巡检：可验证答题等功能，但不计积分、不进排行榜与统计。' : '积分来自答题闯关；问答内容由 AI 依据知识库生成，学习建议仅供复习参考。'"
      v-gather="{ dir: 'down', fx: 'fly' }">
      <template #desc>账号资料、答题积累与每一次提问，都收在这份持续更新的个人记录里。</template>
      <template #tools><button type="button" class="paper-tool" @click="moreOpen = true">学习数据 <span aria-hidden="true">↗</span></button></template>
    </PageBar>

    <!-- 档案首页：只保留一次核心信息，积分与问答不再在多张卡里重复。 -->
    <section class="identity-hero" aria-labelledby="identity-name" v-gather="{ dir: 'left', fx: 'fly', delay: 60 }">
      <svg class="identity-ear" viewBox="0 0 60 150" aria-hidden="true">
        <path d="M30 0v30" class="string" />
        <path d="M30 30C32 66 34 100 38 136" class="stem" />
        <g class="grains">
          <ellipse cx="40" cy="48" rx="5" ry="11" transform="rotate(22 40 48)" />
          <ellipse cx="26" cy="40" rx="5" ry="11" transform="rotate(-14 26 40)" />
          <ellipse cx="42" cy="72" rx="5" ry="11" transform="rotate(26 42 72)" />
          <ellipse cx="28" cy="64" rx="5" ry="11" transform="rotate(-12 28 64)" />
          <ellipse cx="43" cy="96" rx="5" ry="11" transform="rotate(24 43 96)" />
        </g>
      </svg>
      <div class="identity-avatar">
        <el-upload :show-file-list="false" accept="image/jpeg,image/png,image/webp"
          :before-upload="beforeAvatar" :http-request="uploadAvatar" class="avatar-uploader">
          <div class="avatar-wrap">
            <el-avatar :size="104" :src="user?.avatar || undefined" class="avatar">{{ (user?.nickname || user?.username || '用').slice(0, 1) }}</el-avatar>
            <span class="avatar-mask" aria-hidden="true">更换头像</span>
          </div>
          <span class="avatar-hint mono">点击更换 / JPG · PNG · WEBP</span>
        </el-upload>
      </div>

      <div class="identity-main">
        <p class="paper-kicker">OBSERVER PROFILE / 观测员资料</p>
        <div class="identity-name-row">
          <h2 id="identity-name" class="font-callig">{{ user?.nickname || user?.username }}</h2>
          <span class="role-chip">{{ user?.userType === 1 ? '管理员' : '消费者' }}</span>
        </div>
        <p class="identity-account">@{{ user?.username }} · 从化香米知识科普平台</p>
        <div class="identity-actions">
          <button type="button" @click="openNickname">编辑昵称 <span aria-hidden="true">↗</span></button>
          <button type="button" @click="pwdDialog = true">修改密码 <span aria-hidden="true">↗</span></button>
        </div>
      </div>

      <div class="identity-ledger">
        <div class="ink-tile"><i class="ear-ico" aria-hidden="true"><svg viewBox="0 0 14 20"><path class="s" d="M7 1C6.4 7 6 13 5 19"/><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)"/><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)"/><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)"/><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)"/></svg></i><b ref="statPoints" class="font-display">{{ isAdmin ? '—' : (user?.points ?? 0) }}</b><span>{{ isAdmin ? '积分（不计）' : '当前积分' }}</span></div>
        <i aria-hidden="true"></i>
        <div class="ink-tile"><i class="ear-ico" aria-hidden="true"><svg viewBox="0 0 14 20"><path class="s" d="M7 1C6.4 7 6 13 5 19"/><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)"/><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)"/><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)"/><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)"/></svg></i><b ref="statQa" class="font-display">{{ total }}</b><span>问答记录</span></div>
        <i aria-hidden="true"></i>
        <div class="ink-tile"><i class="ear-ico" aria-hidden="true"><svg viewBox="0 0 14 20"><path class="s" d="M7 1C6.4 7 6 13 5 19"/><ellipse class="g" cx="4.6" cy="4" rx="1.8" ry="3.4" transform="rotate(-22 4.6 4)"/><ellipse class="g" cx="8.6" cy="3" rx="1.8" ry="3.4" transform="rotate(16 8.6 3)"/><ellipse class="g" cx="4.2" cy="9" rx="1.8" ry="3.4" transform="rotate(-20 4.2 9)"/><ellipse class="g" cx="8.2" cy="8" rx="1.8" ry="3.4" transform="rotate(14 8.2 8)"/></svg></i><b ref="statAnswered" class="font-display">{{ profile?.totalAnswered ?? 0 }}</b><span>累计答题</span></div>
        <span class="ledger-seal font-callig" aria-hidden="true">档</span>
      </div>
    </section>

    <!-- 学习动线：像首页「六条小径」的编号清单，不再是五张相同卡片。 -->
    <nav class="learning-index" aria-label="学习与功能入口" v-gather="{ dir: 'up', fx: 'fly', delay: 120 }">
      <router-link to="/quiz" class="learning-link">
        <span class="mono">01</span><div><b>答题闯关</b><small>{{ isAdmin ? '巡检入口 · 不计积分' : '十题一册 · 累计积分' }}</small></div><i aria-hidden="true">↗</i>
      </router-link>
      <router-link to="/adaptive" class="learning-link">
        <span class="mono">02</span><div><b>AI 出题官</b><small>按薄弱点自适应出题</small></div><i aria-hidden="true">↗</i>
      </router-link>
      <router-link to="/mistakes" class="learning-link">
        <span class="mono">03</span><div><b>错题本</b><small>查看错因与 AI 讲解</small></div><i aria-hidden="true">↗</i>
      </router-link>
      <router-link to="/qa" class="learning-link">
        <span class="mono">04</span><div><b>稻香 AI 问答</b><small>知识库溯源解答</small></div><i aria-hidden="true">↗</i>
      </router-link>
      <button type="button" class="learning-link" @click="openFlashcards">
        <span class="mono">05</span><div><b>记忆闪卡</b><small>翻转复习薄弱知识</small></div><i aria-hidden="true">↗</i>
      </button>
    </nav>

    <div class="personal-grid">
      <section class="account-sheet paper-sheet corner-marks" v-gather="{ dir: 'left', fx: 'fly', delay: 80 }">
        <header class="sheet-heading">
          <div><p class="paper-kicker">ACCOUNT / 账号</p><h2>基本资料</h2></div>
          <span class="mono">PROFILE 01</span>
        </header>
        <dl class="account-details">
          <div><dt>用户名</dt><dd>{{ user?.username }}</dd></div>
          <div><dt>昵称</dt><dd>{{ user?.nickname || '—' }}<button type="button" @click="openNickname">编辑</button></dd></div>
          <div><dt>密码</dt><dd>••••••••<button type="button" @click="pwdDialog = true">修改</button></dd></div>
          <div><dt>账号角色</dt><dd>{{ user?.userType === 1 ? '管理员' : '消费者' }}</dd></div>
          <div><dt>性别</dt><dd>{{ genderText }}</dd></div>
          <div><dt>出生年份</dt><dd>{{ user?.birthYear ? user.birthYear + ' 年' : '—' }}</dd></div>
          <div><dt>所在地区</dt><dd>{{ user?.region || '—' }}</dd></div>
          <div><dt>身份</dt><dd>{{ user?.identity || '—' }}</dd></div>
          <div class="bio-row"><dt>简介</dt><dd>{{ user?.bio || '—' }}</dd></div>
          <div><dt>使用端</dt><dd>{{ isAdmin ? '管理端 / 用户端巡检' : '个人学习端' }}<button type="button" @click="openProfile">编辑资料</button></dd></div>
        </dl>
        <p class="account-note"><i aria-hidden="true"></i>{{ isAdmin ? '巡检数据不会写入积分与正确率统计。' : '修改密码后需要重新登录；头像支持 jpg、png、webp，大小不超过 5MB。' }}</p>
      </section>

      <section class="history-sheet paper-sheet" v-gather="{ dir: 'right', fx: 'fly', delay: 140 }">
        <header class="sheet-heading">
          <div><p class="paper-kicker">QUESTION LOG / 问答</p><h2>问答轨迹</h2></div>
          <span class="history-count">{{ total }} 条记录</span>
        </header>
        <div class="history-body" data-fit-cap="170">
        <el-empty v-if="history.length === 0" description="还没有问答记录，去问问稻香 AI 吧" :image-size="76" />
        <div v-else class="history-list">
          <article v-for="(item, index) in history" :key="item.id" class="history-item">
            <span class="history-no mono">{{ String((pageNum - 1) * pageSize + index + 1).padStart(2, '0') }}</span>
            <div>
              <h3>{{ item.question }}</h3>
              <p v-if="item.answer">{{ item.answer }}</p>
              <time class="mono">{{ item.createTime?.replace('T', ' ').slice(0, 16) }}</time>
            </div>
          </article>
        </div>
        </div>
        <el-pagination size="small" v-model:current-page="pageNum" :page-size="pageSize" :total="total"
          layout="prev, pager, next" @current-change="loadHistory" class="pager" />
      </section>
    </div>

    <!-- 掌握度 / 周报 / 词云 / 学习画像收进同一纸本抽屉，首屏一屏读完档案 -->
    <StageDrawer v-model="moreOpen" title="学习数据" kicker="LEARNING DATA · 数据" theme="paper-drawer" handle="学习数据" width="min(680px, 94vw)">
      <!-- AI 学习画像 -->
      <section class="learning-profile paper-sheet">
        <header class="sheet-heading profile-heading">
          <div><p class="paper-kicker">LEARNING PROFILE / 学习画像</p><h2>这一季，哪些知识已经抽穗</h2></div>
          <div class="profile-head-notes">
            <span v-if="isAdmin" class="inspect-chip">管理员巡检</span>
            <span class="mono">基于答题记录 · 千问大模型生成建议</span>
          </div>
        </header>

        <div v-if="profileLoading" class="p-loading" v-loading="true" element-loading-text="正在分析你的学习数据…" />
        <template v-else>
          <div v-if="!profile || profile.radar.length === 0" class="p-empty">
            <span class="empty-mark font-callig" aria-hidden="true">秧</span>
            <div><h3>画像还在等第一轮答题</h3><p>完成一册十题后，系统会按知识点生成掌握度画像和提升建议。</p><el-button type="primary" class="btn-ink" @click="$router.push('/quiz')">去答第一册 ↗</el-button></div>
          </div>

          <div v-else class="p-grid">
            <div class="p-radar"><EChart :option="radarOption" height="300px" /></div>
            <div class="p-right">
              <div class="p-chips">
                <div class="chip-stat"><b class="font-display">{{ profile.totalAnswered }}</b><span>累计答题</span></div>
                <div class="chip-stat gold"><b class="font-display">{{ profile.accuracy }}%</b><span>正确率</span></div>
                <div class="chip-stat"><b class="font-display">{{ profile.qaCount }}</b><span>问答次数</span></div>
              </div>
              <div class="p-weak" v-if="profile.weakTags.length">
                <span class="weak-label mono">薄弱知识点 · 点一下去读档案</span>
                <div class="weak-chips">
                  <button v-for="tag in profile.weakTags" :key="tag" type="button" class="weak-chip"
                    :title="`去档案里检索「${tag}」`" @click="router.push({ path: '/search', query: { q: tag } })">{{ tag }}<b aria-hidden="true">↗</b></button>
                </div>
                <div class="weak-path">
                  <span class="path-label mono">补学路径 · 三步补上「{{ topWeak }}」</span>
                  <div class="path-acts">
                    <button type="button" @click="router.push({ path: '/search', query: { q: topWeak } })"><em>一</em><span>读档案</span></button>
                    <button type="button" @click="router.push({ path: '/qa', query: { q: topWeak + '是什么？' } })"><em>二</em><span>问稻香</span></button>
                    <button type="button" @click="router.push('/quiz')"><em>三</em><span>练一轮</span></button>
                  </div>
                </div>
              </div>
              <div class="p-advice" :class="{ degraded: !profile.adviceFromAi }">
                <span class="advice-badge">{{ profile.adviceFromAi ? 'AI 建议' : '通用建议' }}</span>
                <p>{{ profile.advice }}</p>
              </div>
            </div>
          </div>
        </template>
      </section>
      <el-card shadow="never" class="mastery-card fx-card">
        <template #header><div class="card-head"><span class="card-title font-display">掌握度 · 今天该练哪几个</span><span v-if="isAdmin" class="inspect-chip">管理员巡检</span><span class="head-sub">正确率 × 记忆衰减，计算每个知识点的复习时机</span></div></template>
        <div v-if="masteryLoading" class="p-loading" v-loading="true" element-loading-text="正在估算掌握度…" />
        <div v-else-if="!mastery.items || !mastery.items.length" class="m-empty">{{ mastery.note || '还没有答题记录，先练一轮再来看。' }}</div>
        <template v-else>
          <div class="m-stats">
            <div class="m-stat"><b class="font-display">{{ mastery.total }}</b><span>覆盖知识点</span></div>
            <div class="m-stat urgent"><b class="font-display">{{ mastery.dueToday }}</b><span>今天该复习</span></div>
            <div class="m-stat"><b class="font-display">{{ mastery.items[0].mastery }}</b><span>最弱一项 /100</span></div>
          </div>
          <ul class="m-list">
            <li v-for="item in mastery.items" :key="item.questionId">
              <span class="m-score" :class="{ low: item.mastery < 60 }">{{ item.mastery }}</span>
              <span class="m-bar"><i :style="{ width: item.mastery + '%' }" :class="{ low: item.mastery < 60 }"></i></span>
              <span class="m-stem" :title="item.stem">{{ item.stem }}</span>
              <span class="m-tag">{{ item.tag }}</span>
              <span class="m-due">{{ item.nextReviewInDays === 0 ? '今天' : item.nextReviewInDays + ' 天后' }}</span>
            </li>
          </ul>
          <p class="m-note">{{ mastery.model }}</p>
        </template>
      </el-card>

      <el-card shadow="never" class="weekly-card fx-card">
        <template #header><div class="card-head"><span class="card-title font-display">AI 学习周报</span><span v-if="isAdmin" class="inspect-chip">管理员巡检</span><span class="head-sub">{{ weekly.weekLabel || '本周' }}</span></div></template>
        <div v-if="weeklyLoading" class="p-loading" v-loading="true" element-loading-text="正在汇总本周数据…" />
        <template v-else>
          <div class="wk-stats">
            <div class="wk-stat"><b class="font-display">{{ weekly.stats?.answered ?? 0 }}</b><span>本周答题</span><i v-if="(weekly.stats?.delta ?? 0) !== 0" :class="weekly.stats.delta > 0 ? 'up' : 'down'">{{ weekly.stats.delta > 0 ? '↑' : '↓' }}{{ Math.abs(weekly.stats.delta) }} vs 上周</i></div>
            <div class="wk-stat gold"><b class="font-display">{{ weekly.stats?.accuracy ?? 0 }}%</b><span>正确率</span></div>
            <div class="wk-stat"><b class="font-display">{{ weekly.stats?.activeDays ?? 0 }}</b><span>活跃天数</span></div>
            <div class="wk-stat"><b class="font-display">{{ weekly.stats?.qaCount ?? 0 }}</b><span>提问次数</span></div>
          </div>
          <div class="wk-report" :class="{ degraded: !weekly.fromAi }"><span class="wk-badge">{{ weekly.fromAi ? 'AI 撰写' : '数据摘要' }}</span><p>{{ weekly.report || '暂无数据' }}</p></div>
        </template>
      </el-card>

      <el-card shadow="never" class="cloud-card fx-card">
        <template #header><div class="card-head"><span class="card-title font-display">我的稻米知识词云</span><span v-if="isAdmin" class="inspect-chip">管理员巡检</span><span class="head-sub">词越大越关心</span></div></template>
        <div v-if="cloudLoading" class="p-loading" v-loading="true" element-loading-text="正在分析你的兴趣…" />
        <EChart v-else-if="cloudData.length" :option="cloudOption" height="250px" />
        <el-empty v-else description="答题或提问后生成你的专属词云" :image-size="70" />
      </el-card>
    </StageDrawer>

    <!-- 记忆闪卡复习 -->
    <el-dialog append-to-body v-model="fcDialog" title="记忆闪卡 · 切换复习" width="440px" @closed="resetFlashcards">
      <div v-if="fcList.length === 0" class="fc-empty"><p>今天的卡片已复习完毕，明天再来巩固。</p></div>
      <template v-else>
        <div class="fc-progress">{{ fcIdx + 1 }} / {{ fcList.length }}<span v-if="fcForgottenCount" class="fc-fc-hint">（含 {{ fcForgottenCount }} 张之前没记住的）</span></div>
        <div class="fc-stage" role="button" tabindex="0" aria-label="翻转记忆卡片" @click="fcFlipped = !fcFlipped" @keydown.enter.prevent="fcFlipped = !fcFlipped" @keydown.space.prevent="fcFlipped = !fcFlipped">
          <div class="fc-flip" :class="{ flipped: fcFlipped }">
            <div class="fc-face front"><span class="fc-tag">{{ currentCard?.tag }}</span><p class="fc-question">{{ currentCard?.front }}</p><span class="fc-tip">点击卡片看答案</span></div>
            <div class="fc-face back"><p class="fc-answer">{{ currentCard?.back }}</p></div>
          </div>
        </div>
        <div class="fc-actions" v-if="fcFlipped"><button class="fc-btn forgot" @click="reviewCard(false)">没记住（明天再来）</button><button class="fc-btn got" @click="reviewCard(true)">记住了</button></div>
      </template>
      <template #footer><el-button @click="fcDialog = false">关闭</el-button></template>
    </el-dialog>

    <el-dialog append-to-body v-model="nicknameDialog" title="修改昵称" width="360px">
      <el-input v-model="nicknameInput" maxlength="50" show-word-limit placeholder="请输入新昵称" />
      <template #footer><el-button @click="nicknameDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveNickname">保存</el-button></template>
    </el-dialog>

    <el-dialog append-to-body v-model="profileDialog" title="编辑资料" width="460px">
      <el-form label-width="76px">
        <el-form-item label="性别">
          <el-radio-group v-model="profileForm.gender">
            <el-radio-button :value="0">保密</el-radio-button>
            <el-radio-button :value="1">男</el-radio-button>
            <el-radio-button :value="2">女</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="出生年份">
          <el-select v-model="profileForm.birthYear" clearable placeholder="未填" style="width:100%">
            <el-option v-for="y in yearOptions" :key="y" :label="y + ' 年'" :value="y" />
          </el-select>
        </el-form-item>
        <el-form-item label="所在地区">
          <el-select v-model="profileForm.region" filterable allow-create clearable placeholder="如 广东·广州" style="width:100%">
            <el-option v-for="r in regionOptions" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="身份">
          <el-select v-model="profileForm.identity" clearable placeholder="未填" style="width:100%">
            <el-option v-for="i in identityOptions" :key="i" :label="i" :value="i" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="profileForm.bio" type="textarea" :rows="2" maxlength="200" show-word-limit placeholder="一句话介绍自己" />
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="profileDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveProfile">保存</el-button></template>
    </el-dialog>

    <el-dialog append-to-body v-model="pwdDialog" title="修改密码" width="400px" @closed="resetPwd">
      <el-form label-width="80px">
        <el-form-item label="原密码"><el-input v-model="pwd.old" type="password" show-password placeholder="请输入原密码" /></el-form-item>
        <el-form-item label="新密码"><el-input v-model="pwd.new1" type="password" show-password placeholder="至少 8 位，含字母和数字" /></el-form-item>
        <el-form-item label="确认新密码"><el-input v-model="pwd.new2" type="password" show-password placeholder="再次输入新密码" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="pwdDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="savePassword">确认修改</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import gsap from 'gsap'
import { ElMessage } from 'element-plus/es/components/message/index'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { qaHistory, getInfo, updateProfile, changePassword, fileUpload, logout, learningProfile,
  weeklyReport, wordcloudData, flashcards, flashcardReview, smartMastery } from '../api'
import 'echarts-wordcloud'
import SceneBackdrop from '../components/SceneBackdrop.vue'
import StageDrawer from '../components/StageDrawer.vue'
import ChapterRail from '../components/ChapterRail.vue'
import PageBar from '../components/PageBar.vue'
import EChart from '../components/EChart.vue'

const moreOpen = ref(false)
/* 数字滚动：积分/问答/答题三处从 0 滚到目标值（归仓·收获的仪式感） */
const statPoints = ref(null)
const statQa = ref(null)
const statAnswered = ref(null)
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const counted = { points: false, qa: false, answered: false }
const animateCount = (el, target) => {
  if (!el) return
  if (reduced || !Number.isFinite(target) || target <= 0) { el.textContent = target ?? '0'; return }
  const o = { n: 0 }
  gsap.to(o, { n: target, duration: 1.4, ease: 'expo.out', onUpdate: () => { el.textContent = Math.round(o.n) } })
}
const maybeCount = () => {
  nextTick(() => {
    if (!counted.points && !isAdmin.value) { animateCount(statPoints.value, user.value?.points ?? 0); counted.points = true }
    if (!counted.qa && total.value > 0) { animateCount(statQa.value, total.value); counted.qa = true }
    if (!counted.answered && profile.value?.totalAnswered > 0) { animateCount(statAnswered.value, profile.value.totalAnswered); counted.answered = true }
  })
}
const store = useUserStore()
const router = useRouter()
const route = useRoute()
const user = computed(() => store.user)
const isAdmin = computed(() => user.value?.userType === 1)
const history = ref([])
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const saving = ref(false)

const profile = ref(null)
const profileLoading = ref(true)
watch([() => user.value?.points, total, () => profile.value?.totalAnswered], maybeCount, { flush: 'post' })
const topWeak = computed(() => (profile.value?.weakTags || [])[0] || '')
const radarOption = computed(() => {
  const tags = profile.value?.radar || []
  return {
    tooltip: { confine: true },
    radar: {
      indicator: tags.map(tag => ({ name: tag.tag, max: 100 })),
      radius: '64%', splitNumber: 4,
      axisName: { color: '#443e30', fontSize: 12 },
      splitArea: { areaStyle: { color: ['rgba(91, 115, 83, .035)', 'rgba(143, 106, 44, .035)'] } },
      splitLine: { lineStyle: { color: 'rgba(33, 31, 25, .18)' } },
      axisLine: { lineStyle: { color: 'rgba(33, 31, 25, .18)' } }
    },
    series: [{
      type: 'radar', symbolSize: 5,
      data: [{
        value: tags.map(tag => tag.mastery), name: '掌握度',
        itemStyle: { color: '#a6331f' },
        lineStyle: { color: '#3d5138', width: 2 },
        areaStyle: { color: 'rgba(91, 115, 83, .2)' },
        label: { show: true, fontSize: 11, color: '#55401a', formatter: value => value.value + '%' }
      }]
    }]
  }
})
const loadProfile = async () => {
  profileLoading.value = true
  try { profile.value = await learningProfile() } catch { /* 请求层已提示 */ }
  profileLoading.value = false
}

const weekly = ref({})
const weeklyLoading = ref(true)
const mastery = ref({ total: 0, dueToday: 0, items: [] })
const masteryLoading = ref(true)
const loadMastery = async () => {
  masteryLoading.value = true
  try { mastery.value = await smartMastery() } catch { /* 请求层已提示 */ }
  masteryLoading.value = false
}
const loadWeekly = async () => {
  weeklyLoading.value = true
  try { weekly.value = await weeklyReport() } catch { /* 请求层已提示 */ }
  weeklyLoading.value = false
}

const cloudData = ref([])
const cloudLoading = ref(true)
const cloudOption = computed(() => ({
  tooltip: { confine: true, formatter: item => `${item.name}：关注度 ${item.value}` },
  series: [{
    type: 'wordCloud', width: '96%', height: '92%', sizeRange: [13, 42],
    rotationRange: [-45, 45], rotationStep: 45, gridSize: 8,
    textStyle: {
      fontFamily: 'Noto Serif SC, serif',
      color: () => ['#3d5138', '#8f6a2c', '#a6331f', '#4a626b', '#55401a'][Math.floor(Math.random() * 5)]
    },
    data: cloudData.value
  }]
}))
const loadCloud = async () => {
  cloudLoading.value = true
  try { cloudData.value = await wordcloudData() } catch { /* 请求层已提示 */ }
  cloudLoading.value = false
}

const fcDialog = ref(false)
const fcList = ref([])
const fcIdx = ref(0)
const fcFlipped = ref(false)
const currentCard = computed(() => fcList.value[fcIdx.value] || null)
const fcForgottenCount = computed(() => fcList.value.filter(card => card.forgotten).length)
const openFlashcards = async () => {
  try { fcList.value = await flashcards() } catch { fcList.value = [] }
  fcIdx.value = 0
  fcFlipped.value = false
  fcDialog.value = true
}
const reviewCard = async (remembered) => {
  const card = currentCard.value
  if (card) flashcardReview(card.questionId, remembered).catch(() => {})
  fcFlipped.value = false
  if (fcIdx.value < fcList.value.length - 1) fcIdx.value++
  else { fcList.value = []; ElMessage.success('今日复习完成，知识点记得更牢了！') }
}
const resetFlashcards = () => { fcIdx.value = 0; fcFlipped.value = false }

const nicknameDialog = ref(false)
const nicknameInput = ref('')
const pwdDialog = ref(false)
const pwd = reactive({ old: '', new1: '', new2: '' })
const loadHistory = async () => {
  const res = await qaHistory({ pageNum: pageNum.value, pageSize })
  history.value = res.records
  total.value = res.total
}
const syncUser = (value) => {
  store.user = value
  localStorage.setItem('user', JSON.stringify(value))
}

const beforeAvatar = (file) => {
  const ok = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type)
  if (!ok) { ElMessage.error('仅支持 jpg、png、webp 图片'); return false }
  if (file.size > 5 * 1024 * 1024) { ElMessage.error('图片不能超过 5MB'); return false }
  return true
}
const uploadAvatar = async ({ file }) => {
  saving.value = true
  try {
    const { url } = await fileUpload(file, 'avatar')
    const value = await updateProfile({ avatar: url })
    syncUser(value)
    ElMessage.success('头像已更新')
  } catch { /* 请求层已提示 */ }
  saving.value = false
}

const openNickname = () => { nicknameInput.value = user.value?.nickname || ''; nicknameDialog.value = true }

/* ---- 扩展资料：性别 / 出生年 / 地区 / 身份 / 简介 ---- */
const profileDialog = ref(false)
const profileForm = reactive({ gender: 0, birthYear: null, region: '', identity: '', bio: '' })
const yearOptions = Array.from({ length: 76 }, (_, i) => 2015 - i)
const regionOptions = ['广东·广州', '广东·佛山', '广东·汕头', '广东·韶关', '广东·梅州', '广东·湛江', '广东·肇庆', '广东·清远', '广西·南宁', '湖南·长沙', '其他']
const identityOptions = ['学生', '稻农', '农技人员', '消费者', '其他']
const genderText = computed(() => ({ 1: '男', 2: '女' }[user.value?.gender] || '保密'))
const openProfile = () => {
  profileForm.gender = user.value?.gender ?? 0
  profileForm.birthYear = user.value?.birthYear ?? null
  profileForm.region = user.value?.region || ''
  profileForm.identity = user.value?.identity || ''
  profileForm.bio = user.value?.bio || ''
  profileDialog.value = true
}
const saveProfile = async () => {
  saving.value = true
  try {
    const value = await updateProfile({
      gender: profileForm.gender,
      birthYear: profileForm.birthYear ?? 0,
      region: profileForm.region || '',
      identity: profileForm.identity || '',
      bio: profileForm.bio || ''
    })
    syncUser(value)
    ElMessage.success('资料已更新')
    profileDialog.value = false
  } catch { /* 请求层已提示 */ }
  saving.value = false
}
const saveNickname = async () => {
  if (!nicknameInput.value.trim()) return ElMessage.warning('昵称不能为空')
  saving.value = true
  try {
    const value = await updateProfile({ nickname: nicknameInput.value.trim() })
    syncUser(value)
    ElMessage.success('昵称已更新')
    nicknameDialog.value = false
  } catch { /* 请求层已提示 */ }
  saving.value = false
}

const resetPwd = () => { pwd.old = ''; pwd.new1 = ''; pwd.new2 = '' }
const savePassword = async () => {
  if (!pwd.old || !pwd.new1 || !pwd.new2) return ElMessage.warning('请填写完整')
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,64}$/.test(pwd.new1)) return ElMessage.warning('新密码至少 8 位，且需包含字母和数字')
  if (pwd.new1 !== pwd.new2) return ElMessage.warning('两次输入的新密码不一致')
  saving.value = true
  try {
    await changePassword({ oldPassword: pwd.old, newPassword: pwd.new1 })
    pwdDialog.value = false
    ElMessage.success('密码已修改，请重新登录')
    try { await logout() } catch { /* 本地登录态始终清理 */ }
    store.logout()
    router.push('/login')
  } catch { /* 请求层已提示 */ }
  saving.value = false
}

onMounted(async () => {
  if (route.query.forcePassword) {
    ElMessage.warning('当前仍是初始口令，请先修改密码')
    pwdDialog.value = true
  }
  try { syncUser(await getInfo()) } catch { /* 请求层已提示 */ }
  loadHistory()
  loadProfile()
  loadWeekly()
  loadCloud()
  loadMastery()
  maybeCount()
})
</script>

<style scoped>
.personal-page { --field-accent: var(--gold-ink); }

/* ---------- 个人档案卷首 ---------- */
.identity-hero { position: relative; display: grid; grid-template-columns: 150px minmax(0, 1fr) auto; gap: clamp(20px, 3vw, 42px); align-items: center; padding: 28px 0 30px; border-block: 1px solid var(--line-strong); }
/* 主题元素：卷首押角干稻穗 + 账尾朱砂档印 */
.identity-ear { position: absolute; right: 4px; top: -10px; width: 40px; height: 100px; opacity: .75; pointer-events: none; transform: rotate(-6deg); }
.identity-ear .string { stroke: var(--line-strong); stroke-width: 1.4; fill: none; }
.identity-ear .stem { stroke: var(--green-deep); stroke-width: 1.6; fill: none; }
.identity-ear .grains ellipse { fill: rgba(143, 106, 44, .32); stroke: rgba(85, 64, 26, .5); stroke-width: .8; }
.ledger-seal {
  align-self: center; margin-left: 14px; width: 40px; height: 40px;
  display: grid; place-items: center; flex: none;
  border: 2px solid var(--cinnabar); color: var(--cinnabar);
  font-size: 22px; transform: rotate(-4deg);
  box-shadow: 0 0 0 1px rgba(166, 51, 31, .25) inset;
  animation: seal-drop .24s var(--ease-out) both;
}
@keyframes seal-drop { from { opacity: 0; transform: scale(1.6) rotate(-14deg); } to { opacity: 1; transform: scale(1) rotate(-4deg); } }
.identity-avatar { display: flex; justify-content: center; }
.avatar-uploader { cursor: pointer; }
.avatar-uploader :deep(.el-upload) { display: flex; flex-direction: column; align-items: center; gap: 10px; }
.avatar-wrap { position: relative; display: inline-block; border-radius: 50%; }
.avatar-wrap::before { content: ""; position: absolute; inset: -7px; border: 1px solid var(--gold); border-radius: 50%; opacity: .62; }
.avatar { background: var(--green-deep); border: 3px solid var(--paper-warm); color: var(--paper-warm); font-family: var(--display); font-size: 34px; box-shadow: 0 0 0 1px var(--line-strong), var(--shadow-soft); transition: transform .18s var(--ease-out); }
.avatar-mask { position: absolute; inset: 3px; display: grid; place-items: center; border-radius: 50%; background: rgba(33, 31, 25, .68); color: var(--paper-warm); font-size: 11px; opacity: 0; transition: opacity .2s ease; }
.avatar-wrap:hover .avatar { transform: rotate(2deg) scale(1.025); }
.avatar-wrap:hover .avatar-mask { opacity: 1; }
.avatar-hint { color: var(--muted); font-size: 8px; letter-spacing: .06em; text-align: center; }
.identity-name-row { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; margin-top: 9px; }
.identity-name-row h2 { margin: 0; color: var(--ink); font-size: clamp(34px, 4vw, 50px); font-weight: 400; line-height: 1.2; }
.role-chip { padding: 3px 10px; border: 1px solid var(--cinnabar); color: var(--cinnabar-deep); font-size: 10px; letter-spacing: .1em; transform: rotate(-2deg); }
.identity-account { margin: 7px 0 0; color: var(--muted); font-size: 12px; }
.identity-actions { display: flex; gap: 20px; margin-top: 15px; }
.identity-actions button { min-height: 38px; padding: 0; border: 0; border-bottom: 1px solid var(--line-strong); background: transparent; color: var(--ink-2); font-size: 12px; cursor: pointer; }
.identity-actions button:hover { border-color: var(--cinnabar); color: var(--cinnabar-deep); }
.identity-ledger { display: flex; align-items: stretch; border-block: 1px solid var(--line); }
.identity-ledger > div { min-width: 92px; padding: 15px 18px; text-align: center; }
.identity-ledger > i { width: 1px; margin-block: 12px; background: var(--line); }
.identity-ledger b { display: block; color: var(--cinnabar-deep); font-size: 28px; font-weight: 500; line-height: 1.2; }
.identity-ledger span { color: var(--muted); font-size: 10px; white-space: nowrap; }

/* ---------- 学习入口：编号清单，不是重复卡片 ---------- */
.learning-index { display: grid; grid-template-columns: repeat(5, 1fr); margin: 22px 0 30px; border-block: 1px solid var(--line); }
.learning-link { position: relative; display: grid; grid-template-columns: 24px 1fr 14px; align-items: center; gap: 8px; min-height: 88px; padding: 14px 14px; border: 0; background: rgba(250, 246, 234, .32); color: var(--ink); text-align: left; cursor: pointer; }
.learning-link + .learning-link { border-left: 1px solid var(--line); }
.learning-link > span { align-self: start; padding-top: 4px; color: var(--cinnabar); font-size: 9px; }
.learning-link b { display: block; font-family: var(--display); font-size: 14px; font-weight: 600; }
.learning-link small { display: block; margin-top: 4px; color: var(--muted); font-size: 9.5px; line-height: 1.5; }
.learning-link > i { color: var(--green-deep); font-style: normal; transition: transform .2s ease; }
.learning-link:hover { background: var(--green-soft); }
.learning-link:hover > i { transform: translate(2px, -2px); }

/* ---------- 两张档案纸：资料与轨迹 ---------- */
.personal-grid { display: grid; grid-template-columns: minmax(300px, .8fr) minmax(0, 1.2fr); gap: 22px; align-items: stretch; }
.paper-sheet { min-width: 0; padding: 22px 24px; background: rgba(253, 250, 241, .8); border: 1px solid var(--line); border-radius: 2px 12px 2px 12px; box-shadow: var(--shadow-soft); }
.sheet-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; padding-bottom: 14px; border-bottom: 2px solid var(--ink); }
.sheet-heading h2 { margin: 7px 0 0; color: var(--ink); font-family: var(--display); font-size: 20px; font-weight: 600; }
.sheet-heading > span { color: var(--muted); font-size: 9px; letter-spacing: .1em; }
.account-details { margin: 0; }
.account-details > div { display: grid; grid-template-columns: 90px 1fr; align-items: center; min-height: 52px; border-bottom: 1px dashed var(--line); }
.account-details dt { color: var(--muted); font-size: 11px; }
.account-details dd { display: flex; align-items: center; justify-content: space-between; gap: 12px; min-width: 0; margin: 0; overflow: hidden; color: var(--ink); font-size: 13px; text-overflow: ellipsis; white-space: nowrap; }
.account-details button { flex: none; min-width: 44px; min-height: 34px; border: 0; background: transparent; color: var(--green-deep); font-size: 11px; cursor: pointer; }
.account-details button:hover { text-decoration: underline; text-underline-offset: 4px; }
.account-note { display: flex; gap: 8px; margin: 16px 0 0; color: var(--muted); font-size: 10.5px; line-height: 1.75; }
.account-note i { flex: none; width: 5px; height: 5px; margin-top: 7px; background: var(--cinnabar); transform: rotate(45deg); }
.history-sheet { display: flex; flex-direction: column; }
.history-count { padding: 3px 9px; border: 1px solid var(--line); }
.history-list { flex: 1; max-height: 360px; overflow-y: auto; }
.history-item { display: grid; grid-template-columns: 32px 1fr; gap: 12px; padding: 15px 0; border-bottom: 1px dashed var(--line); }

/* ---------- 一屏：尺寸只有这一套，矮屏由 v-fit 整体等比缩小，不按视口高度逐项去挤 ---------- */
/* 卷首、入口条保持设计尺寸；下方两张档案纸吃掉剩余高度，问答轨迹在纸内滚动 */
.identity-hero { padding: 14px 0 16px; }
.identity-hero :deep(.avatar) { width: 84px !important; height: 84px !important; font-size: 28px !important; }
.identity-name-row h2 { font-size: clamp(30px, 3.2vw, 42px); }
.identity-actions { margin-top: 10px; }
.identity-ledger > div { padding: 10px 16px 9px; display: grid; justify-items: center; gap: 2px; }
.identity-ledger .ear-ico { color: #e3c894; opacity: .85; width: 12px; height: 17px; }
.identity-ledger b { color: #e3c894; font-size: 24px; }
.identity-ledger span { color: rgba(230, 213, 168, .8); font-size: 10.5px; }
.learning-index { margin: 14px 0 16px; }
.learning-link { min-height: 62px; padding: 10px 14px; }
.learning-link b { font-size: 15px; }
.account-details { display: grid; grid-template-columns: 1fr 1fr; column-gap: 22px; }
.account-details > div { min-height: 36px; grid-template-columns: 72px 1fr; }
.account-details .bio-row { grid-column: 1 / -1; }
.account-details dt { font-size: 12px; }
.account-details dd { font-size: 13px; }
.account-details button { min-height: 28px; font-size: 12px; }
.account-note { margin: 10px 0 0; }
.paper-page { padding-bottom: 20px; }
.account-sheet, .history-sheet { padding: 18px 22px 16px; }
.account-sheet h2, .history-sheet h2 { font-size: 18px; }
.sheet-heading { padding-bottom: 10px; }
.sheet-heading h2 { margin-top: 4px; }
.personal-grid { flex: 1; min-height: 0; grid-template-rows: minmax(0, 1fr); }
.history-sheet { min-height: 0; }
.history-body { flex: 1; min-height: 0; display: flex; flex-direction: column; }
.history-list { flex: 1; max-height: none; min-height: 0; overflow-y: auto; }
.history-item { padding: 12px 0; }
.history-sheet :deep(.el-empty) { padding: 24px 0; }

.history-no { padding-top: 3px; color: var(--cinnabar); font-size: 10px; }
.history-item h3 { margin: 0; color: var(--ink); font-family: var(--serif); font-size: 13.5px; font-weight: 600; line-height: 1.65; }
.history-item p { display: -webkit-box; margin: 5px 0; overflow: hidden; color: var(--muted); font-size: 11.5px; line-height: 1.7; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.history-item time { color: var(--paper-muted); font-size: 9px; }
.pager { justify-content: center; margin-top: auto; padding-top: 14px; }

/* ---------- 学习画像 ---------- */
.learning-profile { margin-top: 0; margin-bottom: 16px; }
.profile-heading { align-items: center; }
.profile-head-notes { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; justify-content: flex-end; }
.profile-head-notes > span { color: var(--muted); font-size: 9px; }
.inspect-chip { padding: 2px 8px; border: 1px solid var(--cinnabar); color: var(--cinnabar-deep) !important; font-size: 10px; white-space: nowrap; }
.p-loading { height: 260px; }
.p-empty { display: flex; align-items: center; justify-content: center; gap: 28px; min-height: 260px; padding: 28px; }
.empty-mark { display: grid; place-items: center; flex: none; width: 90px; height: 90px; border: 1px solid var(--line-strong); color: var(--green); font-size: 52px; transform: rotate(-3deg); }
.p-empty h3 { margin: 0; color: var(--ink); font-family: var(--display); font-size: 20px; }
.p-empty p { max-width: 520px; margin: 8px 0 18px; color: var(--muted); font-size: 13px; }
.p-grid { display: grid; grid-template-columns: minmax(0, 1.05fr) minmax(340px, .95fr); gap: 30px; align-items: center; padding-top: 20px; }
.p-radar { min-height: 300px; border-right: 1px solid var(--line); }
.p-right { display: flex; flex-direction: column; gap: 16px; }
.p-chips { display: grid; grid-template-columns: repeat(3, 1fr); border-block: 1px solid var(--line); }
.chip-stat { padding: 12px 8px; text-align: center; }
.chip-stat + .chip-stat { border-left: 1px solid var(--line); }
.chip-stat b { display: block; color: var(--green-deep); font-size: 24px; font-weight: 500; }
.chip-stat.gold b { color: var(--cinnabar-deep); }
.chip-stat span { color: var(--muted); font-size: 10px; }
.weak-label, .path-label { color: var(--muted); font-size: 9px; letter-spacing: .08em; }
.weak-chips { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 10px; }
.weak-chip { display: inline-flex; align-items: center; gap: 7px; min-height: 38px; padding: 0 12px; border: 1px solid rgba(166, 51, 31, .35); background: rgba(166, 51, 31, .04); color: var(--cinnabar-deep); font-size: 12px; cursor: pointer; }
.weak-chip:hover { background: var(--cinnabar); border-color: var(--cinnabar); color: var(--paper-warm); }
.weak-path { margin-top: 16px; padding-top: 14px; border-top: 1px dashed var(--line); }
.path-acts { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 10px; }
.path-acts button { display: inline-flex; align-items: center; gap: 7px; min-height: 40px; padding: 0 12px; border: 1px solid var(--line-strong); background: transparent; color: var(--ink); font-size: 11px; cursor: pointer; }
.path-acts button:hover { background: var(--ink); color: var(--paper-warm); }
.path-acts em { font-style: normal; color: var(--cinnabar); }
.p-advice, .wk-report { position: relative; padding: 17px 16px 13px; border: 1px solid rgba(143, 106, 44, .28); border-left: 3px solid var(--gold); background: rgba(241, 230, 203, .45); }
.advice-badge, .wk-badge { position: absolute; top: -10px; left: 12px; padding: 2px 9px; background: var(--gold-ink); color: var(--paper-warm); font-size: 9px; letter-spacing: .1em; }
.p-advice p, .wk-report p { margin: 4px 0 0; color: var(--ink-2); font-size: 12.5px; line-height: 1.85; white-space: pre-line; }
.p-advice.degraded, .wk-report.degraded { border-left-color: var(--muted); }
.p-advice.degraded .advice-badge, .wk-report.degraded .wk-badge { background: var(--green-deep); }

/* ---------- 抽屉里的掌握度 / 周报 / 词云 ---------- */
.card-head { display: flex; align-items: baseline; gap: 10px; flex-wrap: wrap; }
.card-title { color: var(--ink); font-size: 16px; }
.head-sub { color: var(--muted); font-size: 10px; }
.mastery-card, .weekly-card, .cloud-card { margin-bottom: 16px; }
.m-empty { padding: 24px 10px; color: var(--muted); text-align: center; }
.m-stats, .wk-stats { display: grid; grid-template-columns: repeat(3, 1fr); border-block: 1px solid var(--line); }
.wk-stats { grid-template-columns: repeat(4, 1fr); }
.m-stat, .wk-stat { padding: 12px 6px; text-align: center; }
.m-stat + .m-stat, .wk-stat + .wk-stat { border-left: 1px solid var(--line); }
.m-stat b, .wk-stat b { display: block; color: var(--green-deep); font-size: 23px; font-weight: 500; }
.m-stat.urgent b { color: var(--cinnabar-deep); }
.m-stat span, .wk-stat span { color: var(--muted); font-size: 9.5px; }
.wk-stat i { display: block; color: var(--muted); font-size: 9px; font-style: normal; }
.wk-stat i.up { color: var(--green-deep); }
.wk-stat i.down { color: var(--cinnabar-deep); }
.m-list { margin: 14px 0 0; padding: 0; list-style: none; }
.m-list li { display: grid; grid-template-columns: 36px 78px minmax(0, 1fr) auto auto; align-items: center; gap: 10px; min-height: 52px; border-bottom: 1px dashed var(--line); }
.m-score { color: var(--green-deep); font-family: var(--mono); }
.m-score.low { color: var(--cinnabar-deep); }
.m-bar { height: 3px; background: var(--line); }
.m-bar i { display: block; height: 100%; background: var(--green); transition: width .5s var(--ease-out); }
.m-bar i.low { background: var(--cinnabar); }
.m-stem { overflow: hidden; color: var(--ink-2); font-size: 11.5px; text-overflow: ellipsis; white-space: nowrap; }
.m-tag, .m-due { color: var(--muted); font-size: 9.5px; white-space: nowrap; }
.m-due { padding: 2px 6px; border: 1px solid var(--line); }
.m-note { margin: 12px 0 0; color: var(--muted); font-size: 10px; }
.wk-report { margin-top: 20px; }

/* ---------- 闪卡与弹窗 ---------- */
.fc-empty { padding: 28px 0; color: var(--muted); text-align: center; }
.fc-progress { margin-bottom: 12px; color: var(--muted); font-family: var(--mono); font-size: 11px; text-align: center; }
.fc-fc-hint { color: var(--cinnabar-deep); }
.fc-stage { cursor: pointer; }
.fc-flip { position: relative; height: 220px; }
.fc-face {
  position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 12px; padding: 24px; border: 1px solid var(--line-strong);
  transition: opacity 200ms var(--ease-out), transform 200ms var(--ease-out);
}
.fc-face.front { background: var(--green-deep); color: var(--paper-warm); }
.fc-face.back { background: var(--paper); color: var(--ink); opacity: 0; transform: translateY(4px); pointer-events: none; }
.fc-flip.flipped .fc-face.front { opacity: 0; transform: translateY(-4px); pointer-events: none; }
.fc-flip.flipped .fc-face.back { opacity: 1; transform: none; pointer-events: auto; }
.fc-tag { padding: 2px 10px; border: 1px solid rgba(250, 246, 234, .35); font-size: 10px; }
.fc-question { margin: 0; font-family: var(--serif); font-size: 16px; line-height: 1.8; text-align: center; }
.fc-tip { color: rgba(250, 246, 234, .65); font-size: 10px; }
.fc-answer { max-height: 100%; margin: 0; overflow-y: auto; font-size: 13px; line-height: 1.9; white-space: pre-wrap; }
.fc-actions { display: flex; gap: 10px; margin-top: 16px; }
.fc-btn { flex: 1; min-height: 44px; border: 1px solid var(--line-strong); cursor: pointer; }
.fc-btn.forgot { background: var(--paper); color: var(--cinnabar-deep); }
.fc-btn.got { background: var(--green-deep); color: var(--paper-warm); }

@media (max-width: 1080px) {
  .identity-hero { grid-template-columns: 130px 1fr; }
  .identity-ledger { grid-column: 1 / -1; justify-content: center; }
  .learning-index { grid-template-columns: repeat(3, 1fr); }
  .learning-link:nth-child(4) { border-left: 0; border-top: 1px solid var(--line); }
  .learning-link:nth-child(5) { border-top: 1px solid var(--line); }
  .personal-grid { grid-template-columns: 1fr; }
  .p-grid { grid-template-columns: 1fr; }
  .p-radar { border-right: 0; border-bottom: 1px solid var(--line); }
}
@media (max-width: 680px) {
  .identity-hero { grid-template-columns: 1fr; text-align: center; }
  .identity-name-row, .identity-actions { justify-content: center; }
  .paper-kicker { justify-content: center; }
  .identity-ledger > div { min-width: 0; flex: 1; padding-inline: 8px; }
  .learning-index { grid-template-columns: 1fr; }
  .learning-link + .learning-link, .learning-link:nth-child(4), .learning-link:nth-child(5) { border-top: 1px solid var(--line); border-left: 0; }
  .learning-link { min-height: 72px; }
  .paper-sheet { padding: 18px 16px; }
  .sheet-heading, .profile-heading { flex-direction: column; }
  .profile-head-notes { justify-content: flex-start; }
  .p-empty { flex-direction: column; text-align: center; }
  .account-details > div { grid-template-columns: 76px 1fr; }
  .m-list li { grid-template-columns: 32px 58px minmax(0, 1fr); }
  .m-tag, .m-due { display: none; }
  .wk-stats { grid-template-columns: repeat(2, 1fr); }
}
@media (prefers-reduced-motion: reduce) {
  .avatar, .avatar-mask, .learning-link > i, .fc-flip { transition: none; }
  .empty-mark, .role-chip { transform: none; }
}
</style>
