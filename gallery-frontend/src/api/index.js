import request from './request'

// 认证：登录返回 { token, id, nickname, role, roles, permissions ... }
export const authApi = {
  login: (data) => request.post('/auth/login', data),
  register: (data) => request.post('/auth/register', data),
  // 图形验证码：返回 { captchaId, image(base64), expireSeconds }
  captcha: () => request.get('/auth/captcha'),
  logout: () => request.post('/auth/logout'),
  me: () => request.get('/auth/me'),
  updateNickname: (nickname) => request.put('/auth/me/nickname', { nickname }),
  // 上传自己的头像：任意已登录用户都可用，返回最新的当前用户信息
  uploadAvatar: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request.post('/auth/me/avatar', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  profile: () => request.get('/profile'),
  updateProfile: (data) => request.put('/profile', data)
}

// 首页站点统计：粉丝数 / 被点赞数 / 被收藏数
export const statsApi = {
  overview: (opts = {}) => request.get('/stats', { ...opts })
}

// 用户与角色（管理员）
export const userApi = {
  page: (params) => request.get('/admin/users', { params }),
  detail: (id) => request.get(`/admin/users/${id}`),
  create: (data) => request.post('/admin/users', data),
  update: (id, data) => request.put(`/admin/users/${id}`, data),
  updateStatus: (id, status) => request.put(`/admin/users/${id}/status`, null, { params: { status } }),
  updateRoles: (id, roleCodes) => request.put(`/admin/users/${id}/roles`, { roleCodes }),
  resetPassword: (id, password) => request.put(`/admin/users/${id}/password`, { password }),
  remove: (id) => request.delete(`/admin/users/${id}`)
}

export const roleApi = {
  list: () => request.get('/admin/roles'),
  permissionsAll: () => request.get('/admin/roles/permissions'),
  updatePermissions: (id, permissionCodes) => request.put(`/admin/roles/${id}/permissions`, { permissionCodes })
}

// 商品
export const goodsApi = {
  page: (params, opts = {}) => request.get('/goods', { params, ...opts }),
  detail: (id) => request.get(`/goods/${id}`),
  create: (data) => request.post('/goods', data),
  update: (id, data) => request.put(`/goods/${id}`, data),
  remove: (id) => request.delete(`/goods/${id}`),
  changeStatus: (id, status) => request.put(`/goods/${id}/status`, null, { params: { status } }),
  changeStock: (id, price, stock) => request.put(`/goods/${id}/stock`, { price, stock })
}

// 收货地址
export const addressApi = {
  list: () => request.get('/addresses'),
  create: (data) => request.post('/addresses', data),
  update: (id, data) => request.put(`/addresses/${id}`, data),
  remove: (id) => request.delete(`/addresses/${id}`),
  setDefault: (id) => request.put(`/addresses/${id}/default`)
}

// 订单（支付/发货/收货/取消都是 PUT）
export const orderApi = {
  page: (params) => request.get('/orders', { params }),
  detail: (id) => request.get(`/orders/${id}`),
  create: (data) => request.post('/orders', data),
  pay: (id) => request.put(`/orders/${id}/pay`),
  ship: (id) => request.put(`/orders/${id}/ship`),
  complete: (id) => request.put(`/orders/${id}/complete`),
  cancel: (id) => request.put(`/orders/${id}/cancel`),
  refund: (id) => request.put(`/orders/${id}/refund`)
}

// 通知
export const noticeApi = {
  page: (params, opts = {}) => request.get('/notices', { params, ...opts }),
  create: (data) => request.post('/notices', data),
  remove: (id) => request.delete(`/notices/${id}`)
}

// 打赏
export const rewardApi = {
  page: (params) => request.get('/rewards', { params }),
  total: (opts = {}) => request.get('/rewards/total', opts),
  create: (amount) => request.post('/rewards', { amount })
}

// 文件上传（图片白名单）
export const fileApi = {
  upload: (file) => {
    const form = new FormData()
    form.append('file', file)
    return request.post('/files/upload', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  }
}

// 作品与合集：由 YouTing-151 实现
export const workApi = {
  page: (params, opts = {}) => request.get('/works', { params, ...opts }),
  detail: (id) => request.get(`/works/${id}`),
  create: (data) => request.post('/works', data),
  update: (id, data) => request.put(`/works/${id}`, data),
  remove: (id) => request.delete(`/works/${id}`),
  like: (id) => request.post(`/works/${id}/like`),
  unlike: (id) => request.delete(`/works/${id}/like`),
  collect: (id) => request.post(`/works/${id}/collect`),
  uncollect: (id) => request.delete(`/works/${id}/collect`),
  collected: () => request.get('/works/collected')
}
export const collectionApi = {
  // 默认返回树形结构（含 children），tree=false 返回扁平列表
  tree: (params) => request.get('/collections', { params }),
  list: () => request.get('/collections', { params: { tree: false } }),
  create: (data) => request.post('/collections', data),
  update: (id, data) => request.put(`/collections/${id}`, data),
  remove: (id) => request.delete(`/collections/${id}`)
}

// 评论（含 1-5 星评分与评论点赞）
export const commentApi = {
  page: (workId, params) => request.get(`/works/${workId}/comments`, { params }),
  create: (workId, content, rating = 5) => request.post(`/works/${workId}/comments`, { content, rating }),
  remove: (id) => request.delete(`/comments/${id}`),
  like: (id) => request.post(`/comments/${id}/like`),
  unlike: (id) => request.delete(`/comments/${id}/like`)
}

// 消息：售后咨询（用户联系客服/博主）+ 用户私信 + 后台查看会话
export const messageApi = {
  conversations: () => request.get('/messages/conversations'),
  startService: () => request.post('/messages/service/start'),
  startPrivate: (userId) => request.post('/messages/conversations/private', { userId }),
  startWithBlogger: () => request.post('/messages/conversations/blogger'),
  messages: (convId, params = {}) => request.get(`/messages/conversations/${convId}/messages`, { params }),
  send: (convId, content) => request.post(`/messages/conversations/${convId}/messages`, { content }),
  searchUsers: (keyword) => request.get('/messages/users', { params: { keyword } }),
  // 后台
  adminService: (params) => request.get('/admin/conversations/service', { params }),
  adminPrivate: (params) => request.get('/admin/conversations/private', { params })
}

// 举报：登录用户可举报评论/用户；博主、管理员在后台查看处理
export const reportApi = {
  create: (data) => request.post('/reports', data),
  mine: (params) => request.get('/reports/mine', { params }),
  page: (params) => request.get('/admin/reports', { params }),
  handle: (id, data) => request.put(`/admin/reports/${id}/handle`, data)
}

// 站内通知：消息、举报处理、订单/发货等事件
export const notificationApi = {
  page: (params) => request.get('/notifications', { params }),
  unreadCount: () => request.get('/notifications/unread-count'),
  read: (id) => request.put(`/notifications/${id}/read`),
  readAll: () => request.put('/notifications/read-all')
}