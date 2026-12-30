<template>
  <div class="personal-grid">
    <section class="account-sheet paper-sheet corner-marks" v-tilt="{ max: 2.5, base: -0.5, lift: 6 }" v-gather="{ dir: 'left', fx: 'fly', delay: 80 }">
      <header class="sheet-heading">
        <div><p class="paper-kicker">ACCOUNT / 账号</p><h2>基本资料</h2></div>
        <span class="mono">PROFILE 01</span>
      </header>
      <dl class="account-details">
        <div><dt>用户名</dt><dd>{{ user?.username }}</dd></div>
        <div><dt>昵称</dt><dd>{{ user?.nickname || '—' }}<button type="button" @click="emit('edit-nickname')">编辑</button></dd></div>
        <div><dt>密码</dt><dd>••••••••<button type="button" @click="emit('change-password')">修改</button></dd></div>
        <div><dt>账号角色</dt><dd>{{ user?.userType === 1 ? '管理员' : '消费者' }}</dd></div>
        <div><dt>性别</dt><dd>{{ genderText }}</dd></div>
        <div><dt>出生年份</dt><dd>{{ user?.birthYear ? user.birthYear + ' 年' : '—' }}</dd></div>
        <div><dt>所在地区</dt><dd>{{ user?.region || '—' }}</dd></div>
        <div><dt>身份</dt><dd>{{ user?.identity || '—' }}</dd></div>
        <div class="bio-row"><dt>简介</dt><dd>{{ user?.bio || '—' }}</dd></div>
        <div><dt>使用端</dt><dd>{{ isAdmin ? '管理端 / 用户端巡检' : '个人学习端' }}<button type="button" @click="emit('edit-profile')">编辑资料</button></dd></div>
      </dl>
      <p class="account-note"><i aria-hidden="true"></i>{{ isAdmin ? '巡检数据不会写入积分与正确率统计。' : '修改密码后需要重新登录；头像支持 jpg、png、webp，大小不超过 5MB。' }}</p>
    </section>

    <section class="history-sheet paper-sheet" v-tilt="{ max: 2.5, base: 0.5, lift: 6 }" v-gather="{ dir: 'right', fx: 'fly', delay: 140 }">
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
      <el-pagination size="small" :current-page="pageNum" @update:current-page="emit('update:pageNum', $event)" :page-size="pageSize" :total="total"
        layout="prev, pager, next" @current-change="emit('page-change')" class="pager" />
    </section>
  </div>
</template>

<script setup>
defineProps({
  user: { type: Object, default: null },
  isAdmin: { type: Boolean, default: false },
  genderText: { type: String, default: '' },
  history: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  pageNum: { type: Number, default: 1 },
  pageSize: { type: Number, default: 10 }
})
const emit = defineEmits(['edit-nickname', 'change-password', 'edit-profile', 'update:pageNum', 'page-change'])
</script>

<style scoped>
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

.account-details { display: grid; grid-template-columns: 1fr 1fr; column-gap: 22px; }
.account-details > div { min-height: 36px; grid-template-columns: 72px 1fr; }
.account-details .bio-row { grid-column: 1 / -1; }
.account-details dt { font-size: 12px; }
.account-details dd { font-size: 13px; }
.account-details button { min-height: 28px; font-size: 12px; }
.account-note { margin: 10px 0 0; }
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

@media (max-width: 1080px) {
  .personal-grid { grid-template-columns: 1fr; }
}
@media (max-width: 680px) {
  .paper-kicker { justify-content: center; }
  .paper-sheet { padding: 18px 16px; }
  .sheet-heading, .profile-heading { flex-direction: column; }
  .account-details > div { grid-template-columns: 76px 1fr; }
}

/* ===== 卷宗档案纸（重设计追加）：标签页 · 装订孔 · 账册行 ===== */
.paper-sheet{position:relative;background:rgba(253,250,241,.94);border-color:var(--line-strong)}
.paper-sheet::before{content:"";position:absolute;top:-1px;left:22px;width:54px;height:7px;background:var(--green-deep)}
.history-sheet::before{background:var(--cinnabar)}
.paper-sheet::after{content:"";position:absolute;top:64px;bottom:18px;left:7px;width:7px;background:radial-gradient(circle at 50% 4px,var(--paper-deep) 3px,rgba(33,31,25,.4) 3.5px,transparent 4px);background-size:7px 46px;pointer-events:none}
.sheet-heading>span{color:var(--gold-ink);font-size:11px;font-weight:600}
.history-count{color:var(--ink-3);font-size:12px;font-weight:600}
.account-details dt{color:var(--ink-3);font-size:12px}
.account-details>div{min-height:44px}
.account-details button{min-height:44px;color:var(--green-ink);font-weight:600}
.account-details button:focus-visible{outline:2px solid var(--cinnabar);outline-offset:2px}
.account-note{color:var(--ink-3);font-size:12px}
.history-no{color:var(--cinnabar-deep);font-size:11px;font-weight:700}
.history-item p{color:var(--ink-3);font-size:12.5px}
.history-item time{color:var(--ink-3);font-size:11px}
.pager :deep(.btn-prev),.pager :deep(.btn-next),.pager :deep(.el-pager li){min-width:44px;min-height:44px;color:var(--ink)}
@media (max-width:680px){.account-details{grid-template-columns:1fr}.paper-sheet::after{display:none}}


/* ===== 归仓 3D：两张档案纸如仓中叠放的粮票账页，错落堆叠、悬停展开 ===== */
.personal-grid{perspective:1400px}
.paper-sheet{
  transform:rotate(-.5deg);
  background-image:linear-gradient(rgba(52,71,79,.05) 1px,transparent 1px);
  background-size:100% 30px;
  box-shadow:
    3px 4px 0 -1px #f3ecd9, 3px 4px 0 0 rgba(143,106,44,.35),
    7px 9px 0 -2px #ece1c8, 7px 9px 0 -1px rgba(143,106,44,.25),
    0 26px 40px -28px rgba(33,31,25,.6);
  transition:box-shadow .35s var(--ease-out);
}
.history-sheet{transform:rotate(.5deg)}
.paper-sheet:hover{
  box-shadow:
    5px 7px 0 -1px #f3ecd9, 5px 7px 0 0 rgba(143,106,44,.4),
    11px 15px 0 -2px #ece1c8, 11px 15px 0 -1px rgba(143,106,44,.3),
    0 40px 56px -30px rgba(33,31,25,.65);
}
.sheet-heading h2{text-shadow:0 1px 0 rgba(208,165,95,.4)}
.account-details>div{transition:background .25s,padding-left .25s var(--ease-out)}
.account-details>div:hover{background:linear-gradient(90deg,rgba(208,165,95,.16),transparent 75%);padding-left:6px}
.history-item{position:relative;transition:transform .28s var(--ease-out),background .28s}
.history-item::before{content:"";position:absolute;left:-8px;top:14px;bottom:14px;width:3px;background:linear-gradient(180deg,#d0a55f,var(--cinnabar));opacity:0;transform:scaleY(.4);transition:opacity .28s,transform .28s var(--ease-out)}
.history-item:hover{transform:translateX(6px);background:linear-gradient(90deg,rgba(208,165,95,.13),transparent 70%)}
.history-item:hover::before{opacity:1;transform:scaleY(1)}
.history-no{display:inline-grid;place-items:center;width:26px;height:26px;border:1px solid rgba(166,51,31,.45);border-radius:50%;background:rgba(253,250,241,.85)}
@media (prefers-reduced-motion:reduce){
  .paper-sheet,.history-sheet{transform:none;transition:none}
  .account-details>div,.history-item,.history-item::before{transition:none}
  .history-item:hover{transform:none}
  .account-details>div:hover{padding-left:0}
}

</style>
