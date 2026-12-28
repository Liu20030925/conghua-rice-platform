// 二十四节气：公历日期取常年值（多数年份相差 ±1 天），仅用于页面文案与阅读节奏，
// 不作农事安排依据；实际交节时刻以天文台发布为准。
const TERMS = [
  { name: '小寒', month: 1, day: 6, note: '仓里的米没动，田面已结薄冰。' },
  { name: '大寒', month: 1, day: 20, note: '一年最冷的时候，也离春最近。' },
  { name: '立春', month: 2, day: 4, note: '风里有了一点暖意，秧田开始翻土。' },
  { name: '雨水', month: 2, day: 19, note: '雨落下来，土松了，水也活了。' },
  { name: '惊蛰', month: 3, day: 6, note: '虫醒了，田里的活计一天多过一天。' },
  { name: '春分', month: 3, day: 21, note: '昼夜平分，秧苗等一场透雨。' },
  { name: '清明', month: 4, day: 5, note: '雨纷纷，秧田水满，绿得发亮。' },
  { name: '谷雨', month: 4, day: 20, note: '谷雨前后，秧苗下田。' },
  { name: '立夏', month: 5, day: 6, note: '水层要浅，日头渐长。' },
  { name: '小满', month: 5, day: 21, note: '秧苗分蘖，田里一天一个样。' },
  { name: '芒种', month: 6, day: 6, note: '抢时插秧，稻与时间赛跑。' },
  { name: '夏至', month: 6, day: 21, note: '日最长，稻在抽穗前攒劲。' },
  { name: '小暑', month: 7, day: 7, note: '天热起来，水要流动才好。' },
  { name: '大暑', month: 7, day: 23, note: '稻田最怕旱，也最借这高温。' },
  { name: '立秋', month: 8, day: 8, note: '稻穗开始低头，风也换了方向。' },
  { name: '处暑', month: 8, day: 23, note: '暑气退下去，灌浆正进行。' },
  { name: '白露', month: 9, day: 8, note: '露水落在稻叶上，夜凉了。' },
  { name: '秋分', month: 9, day: 23, note: '昼夜平分，谷粒开始转黄。' },
  { name: '寒露', month: 10, day: 8, note: '寒露不露，稻子等着收割。' },
  { name: '霜降', month: 10, day: 23, note: '霜下来，稻茬还田，田要歇了。' },
  { name: '立冬', month: 11, day: 7, note: '稻已归仓，田面渐空，露水一日重过一日。' },
  { name: '小雪', month: 11, day: 22, note: '风从北面来，田埂上先起白霜。' },
  { name: '大雪', month: 12, day: 7, note: '田里安静下来，只剩稻茬和风。' },
  { name: '冬至', month: 12, day: 22, note: '日最短，夜最长，米在仓里等一碗热饭。' }
]

const DAY_MS = 24 * 60 * 60 * 1000

/**
 * 按当前日期定位节气：返回当前节气、下一个节气与距下一个节气的天数。
 * 日期是常年值，days 为粗略天数，用于文案提示而非精确时刻。
 */
export function termToday(now = new Date()) {
  const y = now.getFullYear()
  const today = new Date(y, now.getMonth(), now.getDate())
  // 取前一年、当年、次年三段排成一条时间线，跨年（1 月初、12 月末）才不会算错
  const list = []
  for (const yy of [y - 1, y, y + 1]) {
    for (const t of TERMS) {
      list.push({ ...t, date: new Date(yy, t.month - 1, t.day) })
    }
  }
  list.sort((a, b) => a.date - b.date)
  let idx = 0
  for (let i = 0; i < list.length; i++) {
    if (list[i].date.getTime() <= today.getTime()) idx = i
    else break
  }
  const current = list[idx]
  const next = list[idx + 1] || list[0]
  const daysToNext = Math.max(0, Math.round((next.date.getTime() - today.getTime()) / DAY_MS))
  const daysFromCurrent = Math.max(0, Math.round((today.getTime() - current.date.getTime()) / DAY_MS))
  return { current, next, daysToNext, daysFromCurrent }
}

export { TERMS as SOLAR_TERMS }
