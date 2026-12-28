// ESLint 平铺配置（eslint 9 + eslint-plugin-vue）
// 规则基调：Vue3 推荐集 + 少量项目约定；格式类规则不启用（避免与既有代码风格大面积冲突）
import pluginVue from 'eslint-plugin-vue'

export default [
  {
    ignores: ['dist/**', 'node_modules/**', 'public/**'],
  },
  ...pluginVue.configs['flat/recommended'],
  {
    files: ['**/*.vue', '**/*.js'],
    languageOptions: {
      ecmaVersion: 'latest',
      sourceType: 'module',
      globals: {
        // 浏览器与 Pregel Service Worker 环境
        window: 'readonly',
        document: 'readonly',
        navigator: 'readonly',
        localStorage: 'readonly',
        sessionStorage: 'readonly',
        fetch: 'readonly',
        caches: 'readonly',
        self: 'readonly',
        clients: 'readonly',
        skipWaiting: 'readonly',
        clientsClaim: 'readonly',
        console: 'readonly',
        setTimeout: 'readonly',
        setInterval: 'readonly',
        clearTimeout: 'readonly',
        clearInterval: 'readonly',
        requestAnimationFrame: 'readonly',
        AMap: 'readonly',
      },
    },
    rules: {
      // 项目约定：组件名多用单文件名与路由对齐，不强制定义 name
      'vue/multi-word-component-names': 'off',
      // 与既有代码风格保持一致，不做格式强约束
      'vue/max-attributes-per-line': 'off',
      'vue/singleline-html-element-content-newline': 'off',
      'vue/html-self-closing': 'off',
      'vue/html-indent': 'off',
      'vue/html-closing-bracket-newline': 'off',
      'vue/first-attribute-linebreak': 'off',
      'vue/attribute-hyphenation': 'off',
      'vue/attributes-order': 'off',
      'vue/one-component-per-file': 'off',
      // 生产代码不允许 console 与未使用变量（自动修复阶段人工确认）
      'no-console': 'warn',
      'no-unused-vars': ['error', { argsIgnorePattern: '^_' }],
    },
  },
]
