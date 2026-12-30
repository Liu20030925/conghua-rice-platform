import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'

// 依赖拆包：Element Plus / ECharts / html2canvas 体积大且前端使用稳定，
// 拆成独立 chunk 可以让主包更小、升级业务代码时不打断第三方缓存
function manualChunks(id) {
  if (!id.includes('node_modules')) return
  if (id.includes('echarts') || id.includes('zrender') || id.includes('wordcloud')) return 'vendor-charts'
  if (id.includes('element-plus') || id.includes('@element-plus')) return 'vendor-element'
  if (id.includes('html2canvas')) return 'vendor-shot'
  if (id.includes('/three/')) return 'vendor-three'
  if (id.includes('/gsap/') || id.includes('/animejs/')) return 'vendor-anim'
  return 'vendor'
}

// element-plus 2.8.x 没有 es/el-<name> 别名入口，官方 ElementPlusResolver 会回退到根入口，
// 结果把整库都打进包里（实测 814KB 无变化）。这里改成按真实组件目录解析。
const EP_DIR_OVERRIDE = {
  ElDropdownItem: 'dropdown',
  ElDropdownMenu: 'dropdown',
  ElFormItem: 'form',
  ElOption: 'select',
  ElRadioGroup: 'radio',
  ElRadioButton: 'radio',
  ElTableColumn: 'table'
}

function ElementPlusOnDemand(name) {
  if (!name.startsWith('El')) return
  const dir = EP_DIR_OVERRIDE[name]
    || name.replace(/^El/, '').replace(/([a-z0-9])([A-Z])/g, '$1-$2').toLowerCase()
  return { name, from: `element-plus/es/components/${dir}/index` }
}

// 模板里用到的全部 el-* 组件。按需引入是 unplugin 在 transform 阶段注入 import 的，
// esbuild 的扫描器看不见它们，于是 Vite 会在首次进入某个路由时“才发现”新依赖，
// 中途重跑预构建。而重跑要删掉旧的 deps_temp 目录（几十上百个文件），
// 会被宿主的安全删除策略拦下、把 dev server 整个打挂。
// 所以这里把组件清单显式列进 optimizeDeps.include，启动时一次性预构建完。
const EP_USED = [
  'Alert', 'Avatar', 'Button', 'Card', 'Col', 'Dialog', 'Divider', 'Drawer',
  'Dropdown', 'DropdownItem', 'DropdownMenu', 'Empty', 'Form', 'FormItem',
  'Image', 'Input', 'InputNumber', 'Loading', 'Option', 'Pagination',
  'Popconfirm', 'Radio', 'RadioButton', 'RadioGroup', 'Row', 'Select', 'Table', 'TableColumn',
  'Tag', 'Upload'
]
const epDeps = EP_USED.map((n) => ElementPlusOnDemand(`El${n}`))
  .filter(Boolean)
  .map((r) => r.from)

export default defineConfig({
  plugins: [
    vue(),
    // 组件按需引入；样式仍由 main.js 全量引入，保证主题覆写顺序不变
    Components({ resolvers: [ElementPlusOnDemand], dts: false })
  ],
  build: {
    rollupOptions: {
      output: { manualChunks }
    },
    chunkSizeWarningLimit: 700
  },
  // 所有页面都是路由懒加载，靠默认的 entries（只有 index.html）扫不到它们引入的库，
  // 一旦某个路由被首次打开就要重新预构建。这里把 src 全量纳入扫描，
  // 再加上模板里按需引入的 element-plus 组件，一次到位。
  optimizeDeps: {
    entries: ['index.html', 'src/**/*.{vue,js}'],
    include: [...epDeps, 'html2canvas', 'dompurify', 'three']
  },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/uploads': { target: 'http://localhost:8080', changeOrigin: true }
    }
  },
  // 预览生产包时同样需要代理，否则 /api 全部 404，无法做真实性能验证
  preview: {
    port: 4173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/uploads': { target: 'http://localhost:8080', changeOrigin: true }
    }
  }
})
