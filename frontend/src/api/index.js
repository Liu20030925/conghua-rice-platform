import request from './request'

// 账号
export const register = (data) => request.post('/auth/register', data)
export const login = (data) => request.post('/auth/login', data)
export const getInfo = () => request.get('/auth/info')
export const updateProfile = (data) => request.put('/auth/profile', data)
export const changePassword = (data) => request.put('/auth/password', data)
export const logout = () => request.post('/auth/logout')

// 文章
export const articlePage = (params) => request.get('/article/page', { params })
export const articleDetail = (id) => request.get(`/article/${id}`)
export const articleHot = (topN = 10) => request.get('/article/hot/top', { params: { topN } })
export const articleLike = (id) => request.post(`/article/${id}/like`)
export const articleFavorite = (id) => request.post(`/article/${id}/favorite`)
export const categoryList = () => request.get('/article/category/list')
export const articleCategoryStats = () => request.get('/article/category-stats')
export const relatedArticles = (id, limit = 4) => request.get(`/article/${id}/related`, { params: { limit } })

// 语义搜索
export const semanticSearch = (keyword) => request.get('/search', { params: { keyword } })

// 知识星图
export const graphData = () => request.get('/graph')

// AI 学习画像
export const learningProfile = () => request.get('/learning/profile')

// AI 稻事日历
export const riceCalendar = () => request.get('/rice/calendar')

// 智能学习：错题本 / 自适应出题 / 周报 / 划重点 / 追问 / 词云 / 闪卡
export const mistakeList = () => request.get('/smart/mistakes')
export const mistakeExplain = (questionId) => request.get(`/smart/mistakes/explain/${questionId}`)
export const adaptiveQuiz = (difficulty) => request.get('/smart/adaptive', { params: { difficulty: difficulty || undefined } })
export const adaptiveGrade = (sessionId, answers) => request.post('/smart/adaptive/grade', { sessionId, answers })
export const weeklyReport = () => request.get('/smart/weekly')
export const articleHighlight = (id) => request.get(`/smart/article/${id}/highlight`)
export const qaFollowups = (question) => request.get('/smart/qa/followups', { params: { question } })
export const wordcloudData = () => request.get('/smart/wordcloud')
export const flashcards = () => request.get('/smart/flashcards')
export const flashcardReview = (questionId, remembered) => request.post('/smart/flashcards/review', { questionId, remembered })
export const smartMastery = () => request.get('/smart/mastery')

// 评论
export const commentList = (articleId) => request.get(`/comment/${articleId}`)
export const commentCreate = (articleId, content) => request.post(`/comment/${articleId}`, { content })

// 用户投稿（审核通过后发布文章并加入知识库）
export const submissionSubmit = (data) => request.post('/submission', data)
export const submissionMine = (params) => request.get('/submission/mine', { params })
export const submissionWithdraw = (id) => request.put(`/submission/${id}/withdraw`)

// 基地
export const baseList = () => request.get('/base/list')

// 答题
export const quizRandom = (count = 10) => request.get('/quiz/random', { params: { count } })
export const quizSubmit = (answers) => request.post('/quiz/submit', { answers })
export const quizRank = () => request.get('/quiz/rank')

// 问答
export const qaAsk = (question, signal) => request.post('/qa/ask', { question }, { signal })
export const qaHistory = (params) => request.get('/qa/history', { params })
export const qaFeedback = (data) => request.post('/qa/feedback', data)

// 文件
export const fileUpload = (file, type) => {
  const fd = new FormData()
  fd.append('file', file)
  fd.append('type', type)
  return request.post('/file/upload', fd)
}

// 分享卡片
export const shareCreate = (data) => request.post('/share/card', data)
export const shareGet = (token) => request.get(`/share/card/${token}`)
export const shareSaveImage = (token, file) => {
  const fd = new FormData()
  fd.append('file', file)
  return request.post(`/share/card/${token}/image`, fd)
}

// ===== 管理端 =====
export const adminUserPage = (params) => request.get('/admin/user/page', { params })
export const adminUserStatus = (data) => request.put('/admin/user/status', data)

export const adminArticlePage = (params) => request.get('/admin/article/page', { params })
export const adminArticleCreate = (data) => request.post('/admin/article', data)
export const adminArticleUpdate = (data) => request.put('/admin/article', data)
export const adminArticleStatus = (data) => request.put('/admin/article/status', data)
// 封面生成
export const adminCoverSmart = (id) => request.post(`/admin/article/${id}/cover/smart`)
export const adminCoverAi = (id) => request.post(`/admin/article/${id}/cover/ai`, {}, { timeout: 120000 })
export const adminCoverBackfill = () => request.post('/admin/article/cover/backfill')

export const adminCategoryPage = (params) => request.get('/admin/category/page', { params })
export const adminCategoryCreate = (data) => request.post('/admin/category', data)
export const adminCategoryUpdate = (data) => request.put('/admin/category', data)

export const adminCommentPage = (params) => request.get('/admin/comment/page', { params })
export const adminCommentAudit = (data) => request.put('/admin/comment/audit', data)

export const adminSubmissionPage = (params) => request.get('/admin/submission/page', { params })
export const adminSubmissionDetail = (id) => request.get(`/admin/submission/${id}`)
export const adminSubmissionReview = (data) => request.put('/admin/submission/review', data)

export const adminBasePage = (params) => request.get('/admin/base/page', { params })
export const adminBaseCreate = (data) => request.post('/admin/base', data)
export const adminBaseUpdate = (data) => request.put('/admin/base', data)
export const adminBaseStatus = (data) => request.put('/admin/base/status', data)

export const adminQuestionPage = (params) => request.get('/admin/question/page', { params })
export const adminQuestionCreate = (data) => request.post('/admin/question', data)
export const adminQuestionUpdate = (data) => request.put('/admin/question', data)
export const adminQuestionStatus = (id, status) => request.put(`/admin/question/${id}/status`, null, { params: { status } })

export const adminKbPage = (params) => request.get('/admin/kb/document/page', { params })
export const adminKbUpload = (file, title, sourceUnit, sourceUrl) => {
  const fd = new FormData()
  fd.append('file', file)
  if (title) fd.append('title', title)
  if (sourceUnit) fd.append('sourceUnit', sourceUnit)
  if (sourceUrl) fd.append('sourceUrl', sourceUrl)
  return request.post('/admin/kb/document/upload', fd)
}
export const adminKbDelete = (id) => request.delete(`/admin/kb/document/${id}`)
export const adminKbRebuild = (id) => request.post(`/admin/kb/document/${id}/rebuild`)
export const adminKbRestore = (id) => request.post(`/admin/kb/document/${id}/restore`)
export const adminKbChunks = (id) => request.get(`/admin/kb/document/${id}/chunks`)

export const adminAiArticleGenerate = (data) => request.post('/admin/ai/article/generate', data)
export const adminAiQuizGenerate = (data) => request.post('/admin/ai/quiz/generate', data)
export const adminAiAdopt = (id, adoptStatus) => request.put(`/admin/ai/log/${id}/adopt`, { adoptStatus })
export const adminAiQuizImport = (logId) => request.post(`/admin/ai/quiz/${logId}/import`)
export const adminAiArticlePublish = (logId, data) => request.post(`/admin/ai/article/${logId}/publish`, data)
export const adminAiLogPage = (params) => request.get('/admin/ai/log/page', { params })

export const adminDashboardOverview = () => request.get('/admin/dashboard/overview')
export const adminDashboardArticleStats = () => request.get('/admin/dashboard/article-stats')
export const adminDashboardQuizStats = () => request.get('/admin/dashboard/quiz-stats')
export const adminDashboardCategoryStats = () => request.get('/admin/dashboard/category-stats')
export const adminDashboardVisitTrend = () => request.get('/admin/dashboard/visit-trend')
export const adminDashboardQuizAccuracy = () => request.get('/admin/dashboard/quiz-accuracy')

export const adminSafetyKeywords = () => request.get('/admin/ai/safety/keywords')
export const adminSafetyUpdateKeywords = (keywords) => request.put('/admin/ai/safety/keywords', { keywords })
export const adminSafetyLogPage = (params) => request.get('/admin/ai/safety/log/page', { params })
export const adminSafetyReview = (id, safetyStatus) => request.put(`/admin/ai/safety/log/${id}/review`, { safetyStatus })

export const adminSharePage = (params) => request.get('/admin/share/card/page', { params })
export const adminFeedbackStats = () => request.get('/admin/qa/feedback/stats')
export const adminQaGaps = () => request.get('/admin/qa/feedback/gaps')
