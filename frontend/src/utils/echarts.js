/**
 * ECharts 按需引入。
 *
 * 全量 `import * as echarts from 'echarts'` 会把 30+ 种图表全部打进包（本平台只用 6 种），
 * 这里只注册实际用到的图表与组件，构建体积与首屏解析时间都能明显下降。
 *
 * 新增图表类型时，在此处补注册即可，业务组件统一 `import echarts from '@/utils/echarts'`。
 * 注意：`echarts-wordcloud` 内部引用的是 `echarts/lib/echarts`，与本文件的
 * `echarts/core` 共用同一个 `lib/core/echarts` 注册表，所以插件的自注册不会失效。
 */
import * as echarts from 'echarts/core'
import {
  BarChart, LineChart, PieChart, RadarChart, GraphChart,
  MapChart, ScatterChart, EffectScatterChart
} from 'echarts/charts'
import {
  TooltipComponent, LegendComponent, GridComponent, TitleComponent, GeoComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

echarts.use([
  BarChart,
  LineChart,
  PieChart,
  RadarChart,
  GraphChart,
  MapChart,
  ScatterChart,
  EffectScatterChart,
  TooltipComponent,
  LegendComponent,
  GridComponent,
  TitleComponent,
  GeoComponent,
  CanvasRenderer
])

export default echarts
