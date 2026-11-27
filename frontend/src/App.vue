<script setup>

import { computed, ref, onMounted } from 'vue'

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '')
const api = (path) => `${API_BASE_URL}${path}`
const assetUrl = (path) => path?.startsWith('/images/')
  ? `${import.meta.env.BASE_URL}${path.slice(1)}`
  : path

const username = ref('')
const password = ref('')
const message = ref('')
const loggedIn = ref(false)
const homestays = ref([])
const currentUser = ref(null)
const showAdmin = ref(false)
const adminData = ref(null)
const adminUsers = ref([])
const adminHomestays = ref([])
const adminOrders = ref([])
const adminOrderFilter = ref('ALL')
const showAddHomestay = ref(false)
const showAddRoom = ref(false)
const newRoom = ref({
  homestayId: '',
  roomTypeId: '',
  roomNumber: '',
  status: 1
})
const adminRoomTypes = ref([])
const adminRooms = ref([])
const adminRoomKeyword = ref('')
const newHomestay = ref({
  name: '',
  description: '',
  address: '',
  coverImage: '',
  price: ''
})
const adminMessage = ref('')
const selectedHomestay = ref(null)
const roomTypes = ref([])
const selectedRoomType = ref(null)
const rooms = ref([])
const showBooking = ref(false)
const booking = ref({
  roomId: '',
  checkInDate: '',
  checkOutDate: '',
  guestCount: 1,
  contactName: '',
  contactPhone: '',
  remark: ''
})
const bookingMessage = ref('')
const showPayment = ref(false)
const paymentQrCells = ref([])
const paymentNo = ref('')
const paying = ref(false)
const availabilityMessage = ref('请先选择入住和退房日期，再查看房型库存')
const showRegister = ref(false)
const showOrders = ref(false)
const showFavorites = ref(false)
const orders = ref([])
const favoriteIds = ref([])
const galleryIndex = ref(0)
const orderMessage = ref('')
const searchKeyword = ref('')
const maxPrice = ref('')
const filteredHomestays = ref([])
const recommendations = ref([])
const selectedOrder = ref(null)

const roomTypeImages = {
  '大床房': 'https://images.unsplash.com/photo-1616486338812-3dadae4b4ace?auto=format&fit=crop&w=900&q=85',
  '双床房': 'https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=900&q=85',
  '2B2B套房': 'https://images.unsplash.com/photo-1600607687920-4e2a09cf159d?auto=format&fit=crop&w=900&q=85'
}

const galleryImages = computed(() => {
  if (!selectedHomestay.value) return []
  return [
    assetUrl('/images/yunhai-gallery-1.jpg'),
    assetUrl('/images/yunhai-gallery-2.jpg'),
    assetUrl('/images/homestay-gallery-2b2b.jpg')
  ]
})

const favoriteHomestays = computed(() => homestays.value.filter(item => favoriteIds.value.includes(item.id)))
const isFavorite = (homestayId) => favoriteIds.value.includes(homestayId)
const roomTypeImage = (roomType) => assetUrl(roomType.coverImage) || roomTypeImages[roomType.name] || roomTypeImages['大床房']

const bookingNights = computed(() => {
  if (!booking.value.checkInDate || !booking.value.checkOutDate) return 0
  const checkIn = new Date(`${booking.value.checkInDate}T00:00:00`)
  const checkOut = new Date(`${booking.value.checkOutDate}T00:00:00`)
  return Math.max(0, Math.round((checkOut - checkIn) / 86400000))
})

const bookingTotal = computed(() => bookingNights.value * Number(selectedRoomType.value?.price || 0))
const depositAmount = computed(() => bookingTotal.value / 2)

const isFinderCell = (row, column, startRow, startColumn) => {
  const y = row - startRow
  const x = column - startColumn
  if (x < 0 || x > 6 || y < 0 || y > 6) return null
  return x === 0 || x === 6 || y === 0 || y === 6 || (x >= 2 && x <= 4 && y >= 2 && y <= 4)
}

const generatePaymentQr = () => {
  paymentNo.value = `YS${Date.now().toString().slice(-10)}${Math.floor(Math.random() * 900 + 100)}`
  paymentQrCells.value = Array.from({ length: 441 }, (_, index) => {
    const row = Math.floor(index / 21)
    const column = index % 21
    const finder = isFinderCell(row, column, 0, 0)
      ?? isFinderCell(row, column, 0, 14)
      ?? isFinderCell(row, column, 14, 0)
    return finder === null ? Math.random() > 0.52 : finder
  })
}

const homestayGuides = {
  '云宿·山景民宿': {
    intro: '坐落在山谷缓坡上的安静居所，推窗即见层峦与云雾。原木客房、暖色灯光和山风相伴，适合把行程放慢一点。',
    nearby: '步行可至观景步道与山间茶园；清晨适合轻徒步，傍晚可在山脊等待日落。',
    feature: '全景公共露台、围炉茶席、在地早餐与贴心接驳，让山居体验更从容。',
    service: '可提前预约徒步路线讲解、登山杖与雨具借用，也可按纪念日需求布置房间。'
  },
  '云隐·山居雅宿': {
    intro: '藏在山林深处的温暖居所，以木香、晨雾和慢节奏迎接每一位旅人。房间保留充足留白，让自然成为最好的装饰。',
    nearby: '邻近溪谷栈道与古村落，可安排轻徒步、看竹海和在地文化体验。',
    feature: '山景茶室、阅读角、晚安热饮与管家旅行建议，适合放空与短途度假。',
    service: '提供登山背包、手电与简易急救包借用；可协助预约向导、安排古村接驳。'
  },
  '云端·静谧小屋': {
    intro: '远离城市喧闹的小屋，阳光从窗边落下，每一刻都刚好安静。这里适合独处、阅读，也适合和重要的人分享无安排的一天。',
    nearby: '周边有森林步道、咖啡小店和适合拍照的田野景观，驱车可抵达小众观景点。',
    feature: '私享庭院、手冲咖啡器具、高品质床品与投影设备，住得自在也睡得安心。',
    service: '可预约双人野餐篮、篝火茶点与生日投影布置；管家可推荐安静的散步路线。'
  },
  '云栖·庭院雅居': {
    intro: '一座有花有光的城市庭院，在繁忙日常里留出一方松弛角落。青石小径连接客房与公共客厅，回到住处仍有安静的呼吸感。',
    nearby: '临近西湖风景区、云栖竹径与本地茶园，散步、喝茶与看展都很方便。',
    feature: '独立小院、下午茶席、舒适公共客厅和本地茶饮，适合情侣与朋友小聚。',
    service: '可协助预约茶园体验、西湖游船与接送服务；支持花艺、气球和手写卡片主题布置。'
  },
  '云岚·山景小筑': {
    intro: '晨起看山岚缓缓漫过窗前，把黄山的四季都收进一次入住。结束一天山行后，可在窗边喝一杯热茶，让身体和心情慢慢回到松弛状态。',
    nearby: '靠近登山换乘点、古村落与观景平台，黄山南大门及日出观景路线出行便利。',
    feature: '山景落地窗、暖意地暖、烘鞋设备和在地早餐，为登山后的休憩加分。',
    service: '可借用登山杖、雨衣、护膝与保温水壶；可代订换乘、向导及清晨出发早餐。'
  },
  '云海·海风客舍': {
    intro: '海风穿过小巷来到窗前，在这里听浪、看海，也慢慢享受假期。白天去沙滩踩浪，夜晚回到露台看灯火与潮汐，是恰到好处的海边住法。',
    nearby: '步行可到海岸线、沙滩与文艺街区，日出日落、咖啡店与海鲜排档都在附近。',
    feature: '海景露台、冲浪装备寄存、晒衣区与本地海鲜推荐，轻松开启海岛时光。',
    service: '可协助预约帆船出海、潜水体验、赶海和接送机；支持求婚、生日与亲子主题房间布置。'
  },
  '云城·古韵里院': {
    intro: '住进老城巷弄里的静雅院落，在青砖、木门与灯影间感受古都气韵。白日从城墙归来，夜晚在院中喝茶，慢慢读懂这座城。',
    nearby: '临近古城墙、历史街区与特色市集，步行可串联书院门、钟鼓楼等经典路线。',
    feature: '传统庭院、手作茶点、汉服拍照角与夜游路线建议，适合文化漫游和亲子同住。',
    service: '可协助预约讲解、汉服妆造与特色餐厅；可提供亲子手作包和节日灯笼主题布置。'
  },
  '云湖·湖畔慢居': {
    intro: '面朝一湾湖水慢下来，让清晨的薄雾和傍晚的波光陪伴整个假期。窗外是湖面与树影，室内则为你准备了舒适的停留空间。',
    nearby: '湖畔骑行道、湿地公园与游船码头近在咫尺，春赏花、夏观荷、秋骑行、冬看雾。',
    feature: '临湖观景位、草坪休闲区、阅读角和双人自行车，让度假真正慢下来。',
    service: '可免费预约自行车与亲子头盔借用；可代订游船、湖畔下午茶，并提供纪念日房间布置。'
  }
}

const homestayHomepageDetails = {
  '云宿·山景民宿': {
    summary: '藏在安吉山谷的原木民宿，清晨推窗见云雾，傍晚可在露台喝茶看日落。',
    address: '浙江省湖州市安吉县天荒坪镇山谷路 16 号'
  },
  '云隐·山居雅宿': {
    summary: '被山林与溪谷环抱的温暖居所，以木香、晨雾和慢节奏迎接每一位旅人。',
    address: '浙江省丽水市松阳县四都乡竹溪路 28 号'
  },
  '云端·静谧小屋': {
    summary: '远离城市喧闹的田野小屋，拥有私享庭院、手冲咖啡和刚刚好的安静时光。',
    address: '浙江省杭州市临安区天目山镇云端路 9 号'
  },
  '云栖·庭院雅居': {
    summary: '西湖山麓的一座花园庭院，近云栖竹径与茶园，在城市里也能拥有松弛假期。',
    address: '浙江省杭州市西湖区云栖路 18 号'
  },
  '云岚·山景小筑': {
    summary: '黄山脚下的山景小筑，靠近登山换乘点，为每一次山行准备温暖舒适的归处。',
    address: '安徽省黄山市黄山区汤口镇山岚路 6 号'
  },
  '云海·海风客舍': {
    summary: '厦门海岸线旁的海风客舍，步行可到沙滩与文艺街区，把假期交给潮汐和落日。',
    address: '福建省厦门市思明区曾厝垵海风巷 12 号'
  },
  '云城·古韵里院': {
    summary: '藏在古城巷弄的独立院落，青砖木门与灯影相伴，适合慢慢感受古都气韵。',
    address: '陕西省西安市碑林区南门里 28 号'
  },
  '云湖·湖畔慢居': {
    summary: '临湖而居的度假空间，湖畔骑行、湿地漫步与四季波光都在窗前。',
    address: '江苏省苏州市吴中区金庭镇湖畔路 88 号'
  }
}

const getHomestaySummary = (homestay) => homestayHomepageDetails[homestay?.name]?.summary || homestay?.description
const getHomestayAddress = (homestay) => homestayHomepageDetails[homestay?.name]?.address || homestay?.address

const getHomestayGuide = (homestay) => homestayGuides[homestay?.name] || {
  intro: homestay?.description || '在舒适的居停空间里，享受一段自在旅行时光。',
  nearby: '周边有在地餐饮与休闲去处，方便探索目的地的日常风景。',
  feature: '用心准备的舒适客房与贴心服务，等待你的到来。',
  service: '可联系管家咨询出行建议及房间主题布置。'
}

const register = async () => {
  if (!username.value || !password.value) {
    message.value = '请输入用户名和密码'
    return
  }

  try {
    const response = await fetch(
      api('/api/user/register'),
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          username: username.value,
          password: password.value
        })
      }
    )

    const data = await response.text()

    if (response.ok) {
      message.value = '注册成功，请登录'
      showRegister.value = false
      password.value = ''
    } else {
      message.value = data
    }
  } catch (error) {
    message.value = '服务器连接失败'
  }
}

const login = async () => {
  if (!username.value || !password.value) {
    message.value = '请输入用户名和密码'
    return
  }

  try {
    const response = await fetch(
      api('/api/user/login'),
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          username: username.value,
          password: password.value
        })
      }
    )

    const data = response.ok
      ? await response.json()
      : await response.text()

    if (response.ok) {
      localStorage.setItem('token', data.token)
      localStorage.setItem('user', JSON.stringify(data))
      currentUser.value = data
      message.value = ''
      loggedIn.value = true
      loadHomestays()
      loadFavorites()
    } else {
      message.value = data
    }
  } catch (error) {
    message.value = '服务器连接失败'
  }
}

const openAdmin = async () => {
  if (currentUser.value?.role !== 'ADMIN') {
    return
  }

  showOrders.value = false
  selectedHomestay.value = null
  showBooking.value = false
  showAdmin.value = true

  try {
    const headers = {
      Authorization: `Bearer ${localStorage.getItem('token')}`
    }

    const [dashboardResponse, usersResponse, homestaysResponse, ordersResponse] =
      await Promise.all([
        fetch(api('/api/admin/dashboard'), { headers }),
        fetch(api('/api/admin/users'), { headers }),
        fetch(api('/api/admin/homestays'), { headers }),
        fetch(api('/api/admin/orders'), { headers })
      ])

    if (!dashboardResponse.ok) {
      adminData.value = null
      return
    }

    adminData.value = await dashboardResponse.json()
    adminUsers.value = usersResponse.ok ? await usersResponse.json() : []
    adminHomestays.value = homestaysResponse.ok ? await homestaysResponse.json() : []
    adminOrders.value = ordersResponse.ok ? await ordersResponse.json() : []
    await Promise.all([loadAdminRoomTypes(), loadAdminRooms()])
  } catch (error) {
    adminData.value = null
  }
}

const closeAdmin = () => {
  showAdmin.value = false
}

const addAdminHomestay = async () => {
  if (!newHomestay.value.name || !newHomestay.value.address || !newHomestay.value.price) {
    adminMessage.value = '请填写民宿名称、地址和价格'
    return
  }

  try {
    const response = await fetch(
      api('/api/admin/homestay'),
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${localStorage.getItem('token')}`
        },
        body: JSON.stringify({
          name: newHomestay.value.name,
          description: newHomestay.value.description,
          address: newHomestay.value.address,
          coverImage: newHomestay.value.coverImage,
          price: Number(newHomestay.value.price)
        })
      }
    )

    const data = response.ok ? await response.json() : await response.text()

    if (response.ok) {
      adminMessage.value = '民宿添加成功'
      showAddHomestay.value = false
      newHomestay.value = {
        name: '',
        description: '',
        address: '',
        coverImage: '',
        price: ''
      }
      await openAdmin()
    } else {
      adminMessage.value = data
    }
  } catch (error) {
    adminMessage.value = '服务器连接失败'
  }
}

const updateAdminOrderStatus = async (order, status) => {
  try {
    const response = await fetch(
      api(`/api/admin/order/${order.id}/status?status=${status}`),
      {
        method: 'PUT',
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      }
    )

    if (response.ok) {
      await openAdmin()
    }
  } catch (error) {
    console.error(error)
  }
}


const loadAdminRoomTypes = async () => {
  try {
    const response = await fetch(
      api('/api/room-type/list'),
      { headers: { Authorization: `Bearer ${localStorage.getItem('token')}` } }
    )
    adminRoomTypes.value = response.ok ? await response.json() : []
  } catch (error) {
    adminRoomTypes.value = []
  }
}

const loadAdminRooms = async () => {
  try {
    const response = await fetch(
      api('/api/room/list'),
      { headers: { Authorization: `Bearer ${localStorage.getItem('token')}` } }
    )
    adminRooms.value = response.ok ? await response.json() : []
  } catch (error) {
    adminRooms.value = []
  }
}

const addAdminRoom = async () => {
  if (!newRoom.value.homestayId || !newRoom.value.roomTypeId || !newRoom.value.roomNumber) {
    adminMessage.value = '请选择民宿和房型，并填写房间号'
    return
  }

  try {
    const response = await fetch(
      api('/api/room/add'),
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${localStorage.getItem('token')}`
        },
        body: JSON.stringify({
          homestayId: Number(newRoom.value.homestayId),
          roomTypeId: Number(newRoom.value.roomTypeId),
          roomNumber: newRoom.value.roomNumber,
          status: Number(newRoom.value.status)
        })
      }
    )

    if (response.ok) {
      adminMessage.value = '房间添加成功'
      showAddRoom.value = false
      newRoom.value = { homestayId: '', roomTypeId: '', roomNumber: '', status: 1 }
      await loadAdminRooms()
    } else {
      adminMessage.value = await response.text()
    }
  } catch (error) {
    adminMessage.value = '服务器连接失败'
  }
}

const updateAdminRoomStatus = async (room) => {
  const newStatus = room.status === 1 ? 0 : 1

  try {
    const response = await fetch(
      api(`/api/room/${room.id}/status?status=${newStatus}`),
      {
        method: 'PUT',
        headers: { Authorization: `Bearer ${localStorage.getItem('token')}` }
      }
    )

    if (response.ok) {
      await loadAdminRooms()
    } else {
      adminMessage.value = await response.text()
    }
  } catch (error) {
    adminMessage.value = '服务器连接失败'
  }
}

const getAdminHomestayName = (room) =>
  room.homestayName || adminHomestays.value.find(item => item.id === room.homestayId)?.name || '-'

const getAdminRoomType = (room) =>
  adminRoomTypes.value.find(item => item.id === room.roomTypeId)

const filteredAdminRooms = computed(() => {
  const keyword = adminRoomKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return adminRooms.value
  }

  return adminRooms.value.filter(room => {
    const homestayName = getAdminHomestayName(room)
    const roomTypeName = room.roomTypeName || getAdminRoomType(room)?.name || ''
    return [room.id, room.roomNumber, homestayName, roomTypeName]
      .some(value => String(value || '').toLowerCase().includes(keyword))
  })
})

const filteredAdminOrders = computed(() => adminOrderFilter.value === 'ALL'
  ? adminOrders.value
  : adminOrders.value.filter(order => order.status === adminOrderFilter.value))

const jumpToAdminSection = (sectionId, orderFilter = 'ALL') => {
  adminOrderFilter.value = orderFilter
  window.setTimeout(() => {
    document.getElementById(sectionId)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }, 0)
}

const updateHomestayStatus = async (homestay) => {
  const newStatus = homestay.status === 1 ? 0 : 1

  try {
    const response = await fetch(
      api(`/api/admin/homestay/${homestay.id}/status?status=${newStatus}`),
      {
        method: 'PUT',
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      }
    )

    if (response.ok) {
      homestay.status = newStatus
      await openAdmin()
    }
  } catch (error) {
    console.error(error)
  }
}

const loadHomestays = async () => {
  try {
    const response = await fetch(
      api('/api/homestay/list'),
      {
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      }
    )

    if (response.ok) {
      homestays.value = await response.json()
      filteredHomestays.value = homestays.value
      await loadRecommendations()
    }
  } catch (error) {
    console.error(error)
  }
}

const loadRecommendations = async () => {
  try {
    const response = await fetch(api('/api/recommendation/list?limit=3'), {
      headers: { Authorization: `Bearer ${localStorage.getItem('token')}` }
    })
    recommendations.value = response.ok ? await response.json() : []
  } catch (error) {
    recommendations.value = []
  }
}

const loadFavorites = async () => {
  try {
    const response = await fetch(api('/api/favorite/list'), {
      headers: { Authorization: `Bearer ${localStorage.getItem('token')}` }
    })
    favoriteIds.value = response.ok ? (await response.json()).map(item => item.homestayId) : []
  } catch (error) {
    favoriteIds.value = []
  }
}

const toggleFavorite = async () => {
  if (!selectedHomestay.value) return
  const homestayId = selectedHomestay.value.id
  const collected = isFavorite(homestayId)
  try {
    const response = await fetch(api(`/api/favorite/${collected ? 'delete' : 'add'}`), {
      method: collected ? 'DELETE' : 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${localStorage.getItem('token')}`
      },
      body: JSON.stringify({ homestayId })
    })
    if (response.ok) await loadFavorites()
  } catch (error) {
    // 收藏失败不影响浏览和预订流程。
  }
}

const openFavorites = async () => {
  showAdmin.value = false
  showOrders.value = false
  selectedHomestay.value = null
  showBooking.value = false
  showFavorites.value = true
  await loadFavorites()
}

const closeFavorites = () => {
  showFavorites.value = false
}

const filterHomestays = () => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  const price = Number(maxPrice.value)

  filteredHomestays.value = homestays.value.filter(item => {
    const matchKeyword =
      !keyword ||
      item.name.toLowerCase().includes(keyword) ||
      (item.address || '').toLowerCase().includes(keyword)

    const matchPrice =
      !price || Number(item.price) <= price

    return matchKeyword && matchPrice
  })
}

const resetFilter = () => {
  searchKeyword.value = ''
  maxPrice.value = ''
  filteredHomestays.value = homestays.value
}

const viewHomestay = async (item) => {
  selectedHomestay.value = item
  selectedRoomType.value = null
  showBooking.value = false
  showFavorites.value = false
  galleryIndex.value = 0
  rooms.value = []
  booking.value = {
    roomId: '',
    checkInDate: '',
    checkOutDate: '',
    guestCount: 1,
    contactName: currentUser.value?.realName || '',
    contactPhone: currentUser.value?.phone || '',
    remark: ''
  }
  availabilityMessage.value = '请先选择入住和退房日期，再查看房型库存'

  fetch(api('/api/recommendation/behavior'), {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${localStorage.getItem('token')}`
    },
    body: JSON.stringify({ homestayId: item.id, behaviorType: 'VIEW' })
  }).catch(() => {})

  try {
    const response = await fetch(
      api(`/api/room-type/list?homestayId=${item.id}`),
      {
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      }
    )

    if (response.ok) {
      roomTypes.value = await response.json()
    }
  } catch (error) {
    console.error(error)
  }
}

const selectRoomType = (roomType) => {
  if (!booking.value.checkInDate || !booking.value.checkOutDate) {
    availabilityMessage.value = '请先选择入住和退房日期'
    return
  }
  if (!roomType.availableRoomCount) {
    availabilityMessage.value = '该房型在所选日期已订完，请更换房型或日期'
    return
  }
  selectedRoomType.value = roomType
  showBooking.value = true
  bookingMessage.value = ''
}

const openPayment = () => {
  if (!booking.value.checkInDate || !booking.value.checkOutDate) {
    bookingMessage.value = '请选择入住和退房日期'
    return
  }
  if (!booking.value.contactName || !booking.value.contactPhone) {
    bookingMessage.value = '请填写联系人和手机号'
    return
  }
  generatePaymentQr()
  showPayment.value = true
}

const loadRoomTypeAvailability = async () => {
  selectedRoomType.value = null
  showBooking.value = false

  if (!booking.value.checkInDate || !booking.value.checkOutDate) {
    availabilityMessage.value = '请先选择入住和退房日期'
    return
  }
  if (booking.value.checkInDate >= booking.value.checkOutDate) {
    availabilityMessage.value = '退房日期必须晚于入住日期'
    return
  }

  try {
    const response = await fetch(
      api(`/api/room-type/list?homestayId=${selectedHomestay.value.id}&checkInDate=${booking.value.checkInDate}&checkOutDate=${booking.value.checkOutDate}`),
      {
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      }
    )

    if (!response.ok) {
      availabilityMessage.value = await response.text()
      return
    }

    roomTypes.value = await response.json()
    const availableCount = roomTypes.value.reduce(
      (total, roomType) => total + (roomType.availableRoomCount || 0),
      0
    )
    availabilityMessage.value = availableCount
      ? `所选日期共有 ${availableCount} 间房可订，请选择房型`
      : '所选日期已无可订房间，请更换日期'
  } catch (error) {
    availabilityMessage.value = '房型库存查询失败，请稍后重试'
  }
}

const submitBooking = async () => {
  if (!booking.value.checkInDate || !booking.value.checkOutDate) {
    bookingMessage.value = '请选择入住和退房日期'
    return
  }

  if (!booking.value.contactName || !booking.value.contactPhone) {
    bookingMessage.value = '请填写联系人和手机号'
    return
  }

  paying.value = true
  const controller = new AbortController()
  const timeoutId = window.setTimeout(() => controller.abort(), 12000)
  try {
    const response = await fetch(
      api('/api/order/add'),
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${localStorage.getItem('token')}`
        },
        signal: controller.signal,
        body: JSON.stringify({
          homestayId: selectedHomestay.value.id,
          roomTypeId: selectedRoomType.value.id,
          checkInDate: booking.value.checkInDate,
          checkOutDate: booking.value.checkOutDate,
          guestCount: Number(booking.value.guestCount),
          contactName: booking.value.contactName,
          contactPhone: booking.value.contactPhone,
          remark: booking.value.remark
        })
      }
    )

    const data = response.ok
      ? await response.json()
      : await response.text()

    if (response.ok) {
      currentUser.value = {
        ...currentUser.value,
        realName: booking.value.contactName,
        phone: booking.value.contactPhone
      }
      localStorage.setItem('user', JSON.stringify(currentUser.value))
      bookingMessage.value = '预订成功！订单号：' + data.orderNo
      showBooking.value = false
      showPayment.value = false
    } else {
      bookingMessage.value = data
      showPayment.value = false
    }
  } catch (error) {
    bookingMessage.value = error.name === 'AbortError'
      ? '下单请求超时，请确认后端服务已启动后重试'
      : '服务器连接失败，请确认后端服务已启动'
    showPayment.value = false
  } finally {
    window.clearTimeout(timeoutId)
    paying.value = false
  }
}

const backHome = () => {
  selectedHomestay.value = null
  roomTypes.value = []
}

const viewOrderDetail = async (order) => {
  try {
    const response = await fetch(
      api(`/api/order/${order.id}`),
      {
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      }
    )

    if (response.ok) {
      selectedOrder.value = await response.json()
    } else {
      orderMessage.value = await response.text()
    }
  } catch (error) {
    orderMessage.value = '服务器连接失败'
  }
}

const closeOrderDetail = () => {
  selectedOrder.value = null
}

const getOrderStatusText = (status) => {
  const statusMap = {
    PENDING: '待确认',
    CONFIRMED: '已确认',
    COMPLETED: '已完成',
    CANCELLED: '已取消',
    REFUNDED: '已退款'
  }
  return statusMap[status] || status
}

const cancelOrder = async (order) => {
  if (!confirm('确定要取消这个订单吗？')) {
    return
  }

  try {
    const response = await fetch(
      api(`/api/order/${order.id}/cancel`),
      {
        method: 'PUT',
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      }
    )

    const data = response.ok
      ? await response.json()
      : await response.text()

    if (response.ok) {
      await loadOrders()
    } else {
      orderMessage.value = data
    }
  } catch (error) {
    orderMessage.value = '服务器连接失败'
  }
}

const loadOrders = async () => {
  try {
    const response = await fetch(
      api('/api/order/list'),
      {
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      }
    )

    if (response.ok) {
      orders.value = await response.json()
      orderMessage.value = ''
    } else {
      orderMessage.value = await response.text()
    }
  } catch (error) {
    orderMessage.value = '服务器连接失败'
  }
}

const openOrders = async () => {
  selectedHomestay.value = null
  showBooking.value = false
  showOrders.value = true
  showFavorites.value = false
  await loadOrders()
}

const closeOrders = () => {
  showOrders.value = false
}

const logout = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  loggedIn.value = false
  currentUser.value = null
  username.value = ''
  password.value = ''
}

onMounted(() => {
  const token = localStorage.getItem('token')

  if (token) {
    loggedIn.value = true
    currentUser.value = JSON.parse(localStorage.getItem('user'))
    loadHomestays()
    loadFavorites()
  }
})

</script>

<template>
  <div v-if="!loggedIn" class="login-page">
    <div class="login-shell">
      <section class="login-brand-panel">
        <div class="brand-logo-mark">云</div>
        <p class="brand-eyebrow">YUNSU STAY</p>
        <h1>云宿民宿</h1>
        <p>把每一次抵达，变成值得停留的风景。</p>
        <div class="brand-points">
          <span>精选民宿</span>
          <span>安心预订</span>
          <span>自在出行</span>
        </div>
      </section>

      <section class="login-card login-form-panel">
        <p class="form-kicker">欢迎回来</p>
        <h2>{{ showRegister ? '创建账号' : '登录账号' }}</h2>
        <p class="subtitle">{{ showRegister ? '注册后即可开始预订心仪民宿' : '登录后继续探索理想住处' }}</p>

        <div class="form">
          <div class="input-box">
            <input v-model="username" placeholder="请输入用户名" />
          </div>

          <div class="input-box">
            <input
              v-model="password"
              type="password"
              placeholder="请输入密码"
            />
          </div>

          <button
            class="login-btn"
            @click="showRegister ? register() : login()"
          >
            {{ showRegister ? '注册并登录' : '登录' }}
          </button>
        </div>

        <div class="message">{{ message }}</div>

        <div class="register">
          <button
            v-if="!showRegister"
            @click="showRegister = true; message = ''; username = ''; password = ''"
          >
            还没有账号？立即注册
          </button>

          <button
            v-else
            @click="showRegister = false; message = ''; username = ''; password = ''"
          >
            已有账号？返回登录
          </button>
        </div>
      </section>
    </div>
  </div>

  <div v-else class="home-page">
    <header class="header">
      <div class="brand">云宿</div>

      <div class="user-area">
        <span>欢迎，{{ currentUser?.username }}</span>
        <button v-if="currentUser?.role === 'ADMIN'" @click="openAdmin">
          管理后台
        </button>
        <button @click="openFavorites">我的收藏</button>
        <button @click="openOrders">我的订单</button>
        <button @click="logout">退出登录</button>
      </div>
    </header>

    <main class="home-content">

      <!-- 管理员后台 -->
      <div v-if="showAdmin" class="admin-page">
        <button class="back-btn" @click="closeAdmin">
          ← 返回首页
        </button>

        <div class="admin-title">
          <div>
            <h1>管理后台</h1>
            <p>民宿预订系统运营管理</p>
          </div>
        </div>

        <div v-if="adminData" class="admin-stats">
          <button class="admin-stat-card" @click="jumpToAdminSection('admin-users')">
            <span>👥 用户数量</span>
            <strong>{{ adminData.userCount }}</strong>
          </button>

          <button class="admin-stat-card" @click="jumpToAdminSection('admin-homestays')">
            <span>🏠 民宿数量</span>
            <strong>{{ adminData.homestayCount }}</strong>
          </button>

          <button class="admin-stat-card" @click="jumpToAdminSection('admin-orders')">
            <span>📋 订单数量</span>
            <strong>{{ adminData.orderCount }}</strong>
          </button>

          <button class="admin-stat-card" @click="jumpToAdminSection('admin-orders', 'PENDING')">
            <span>⏳ 待处理订单</span>
            <strong>{{ adminData.pendingOrderCount }}</strong>
          </button>

          <button class="admin-stat-card" @click="jumpToAdminSection('admin-orders', 'COMPLETED')">
            <span>✅ 已完成订单</span>
            <strong>{{ adminData.completedOrderCount }}</strong>
          </button>
        </div>

        <section id="admin-users" class="admin-section">
          <div class="admin-section-title">
            <div class="admin-section-heading">
              <h2>用户管理</h2>
              <span class="admin-section-count">{{ adminUsers.length }} 位用户</span>
            </div>
          </div>

          <div class="admin-table">
            <div class="admin-table-row admin-table-head">
              <span>ID</span>
              <span>用户名</span>
              <span>角色</span>
              <span>状态</span>
            </div>

            <div
              v-for="user in adminUsers"
              :key="user.id"
              class="admin-table-row"
            >
              <span>{{ user.id }}</span>
              <strong>{{ user.username }}</strong>
              <span>{{ user.role }}</span>
              <span>{{ user.status === 1 ? '正常' : '禁用' }}</span>
            </div>
          </div>
        </section>

        <section id="admin-homestays" class="admin-section">
          <div class="admin-section-title">
            <div class="admin-section-heading">
              <h2>民宿管理</h2>
              <span class="admin-section-count">{{ adminHomestays.length }} 家民宿</span>
            </div>

            <button
              class="admin-action-btn admin-action-btn--primary"
              @click="showAddHomestay = !showAddHomestay"
            >
              {{ showAddHomestay ? '取消添加' : '新增民宿' }}
            </button>
          </div>

          <div v-if="showAddHomestay" class="admin-add-form admin-form-card">
            <input v-model="newHomestay.name" placeholder="民宿名称">
            <input v-model="newHomestay.address" placeholder="地址">
            <input v-model="newHomestay.price" type="number" placeholder="价格">
            <input v-model="newHomestay.coverImage" placeholder="图片地址">
            <textarea v-model="newHomestay.description" placeholder="描述"></textarea>

            <button
              class="admin-action-btn admin-action-btn--primary"
              @click="addAdminHomestay"
            >
              保存民宿
            </button>

            <p class="admin-form-message">{{ adminMessage }}</p>
          </div>

          <div class="admin-table">
            <div class="admin-table-row admin-table-head">
              <span>ID</span>
              <span>民宿名称</span>
              <span>价格</span>
              <span>状态</span>
              <span>操作</span>
            </div>

            <div
              v-for="homestay in adminHomestays"
              :key="homestay.id"
              class="admin-table-row"
            >
              <span>{{ homestay.id }}</span>
              <strong>{{ homestay.name }}</strong>
              <span>¥{{ homestay.price }}</span>
              <span>
                {{ homestay.status === 1 ? '上架' : '下架' }}
              </span>
              <button
                class="admin-action-btn admin-action-btn--secondary"
                @click="updateHomestayStatus(homestay)"
              >
                {{ homestay.status === 1 ? '下架' : '上架' }}
              </button>
            </div>
          </div>
        
</section>

        <section id="admin-rooms" class="admin-section">
          <div class="admin-section-title">
            <div class="admin-section-heading">
              <h2>房间管理</h2>
              <span class="admin-section-count">
                {{ adminRoomKeyword ? `筛选到 ${filteredAdminRooms.length} / ${adminRooms.length}` : `${adminRooms.length} 间房间` }}
              </span>
            </div>

            <div class="admin-room-actions">
              <input
                v-model="adminRoomKeyword"
                class="admin-room-search"
                type="search"
                placeholder="搜索民宿、房间号或房型"
                aria-label="搜索房间"
              >
              <button
                class="admin-action-btn admin-action-btn--primary"
                @click="showAddRoom = !showAddRoom"
              >
                {{ showAddRoom ? '取消添加' : '新增房间' }}
              </button>
            </div>
          </div>

          <div v-if="showAddRoom" class="admin-add-form admin-form-card">
            <select v-model="newRoom.homestayId">
              <option value="">请选择民宿</option>
              <option v-for="homestay in adminHomestays" :key="homestay.id" :value="homestay.id">
                {{ homestay.name }}
              </option>
            </select>

            <select v-model="newRoom.roomTypeId">
              <option value="">请选择房型</option>
              <option
                v-for="roomType in adminRoomTypes.filter(item => Number(item.homestayId) === Number(newRoom.homestayId))"
                :key="roomType.id"
                :value="roomType.id"
              >
                {{ roomType.name }} · ¥{{ roomType.price }}/晚
              </option>
            </select>

            <input v-model="newRoom.roomNumber" placeholder="房间号，例如 101">

            <select v-model="newRoom.status">
              <option :value="1">可用</option>
              <option :value="0">停用</option>
            </select>

            <button
              class="admin-action-btn admin-action-btn--primary"
              @click="addAdminRoom"
            >
              保存房间
            </button>
          </div>

          <div class="admin-table admin-room-table">
            <div class="admin-table-row admin-table-head">
              <span>房间ID</span>
              <span>所属民宿</span>
              <span>房间号</span>
              <span>房型</span>
              <span>价格</span>
              <span>状态</span>
              <span>操作</span>
            </div>

            <div v-for="room in filteredAdminRooms" :key="room.id" class="admin-table-row">
              <span>{{ room.id }}</span>
              <span>{{ getAdminHomestayName(room) }}</span>
              <strong>{{ room.roomNumber }}</strong>
              <span>{{ room.roomTypeName || getAdminRoomType(room)?.name || '-' }}</span>
              <span>¥{{ room.price || getAdminRoomType(room)?.price || '-' }}</span>
              <span>{{ room.status === 1 ? '可用' : '停用' }}</span>
              <button
                class="admin-action-btn admin-action-btn--secondary"
                @click="updateAdminRoomStatus(room)"
              >
                {{ room.status === 1 ? '停用' : '启用' }}
              </button>
            </div>

            <div v-if="filteredAdminRooms.length === 0" class="admin-room-empty">
              没有找到匹配的房间
            </div>
          </div>
        </section>

        <section id="admin-orders" class="admin-section">
          <div class="admin-section-title">
            <div class="admin-section-heading">
              <h2>订单管理</h2>
              <span class="admin-section-count">{{ filteredAdminOrders.length }} / {{ adminOrders.length }} 笔订单</span>
            </div>
            <div class="admin-order-filters" aria-label="订单状态筛选">
              <button :class="{ active: adminOrderFilter === 'ALL' }" @click="adminOrderFilter = 'ALL'">全部</button>
              <button :class="{ active: adminOrderFilter === 'PENDING' }" @click="adminOrderFilter = 'PENDING'">待确认</button>
              <button :class="{ active: adminOrderFilter === 'CONFIRMED' }" @click="adminOrderFilter = 'CONFIRMED'">已确认</button>
              <button :class="{ active: adminOrderFilter === 'COMPLETED' }" @click="adminOrderFilter = 'COMPLETED'">已完成</button>
              <button :class="{ active: adminOrderFilter === 'CANCELLED' }" @click="adminOrderFilter = 'CANCELLED'">已取消</button>
            </div>
            <button
              v-if="adminOrderFilter !== 'ALL'"
              class="admin-action-btn admin-action-btn--secondary"
              @click="adminOrderFilter = 'ALL'"
            >
              查看全部订单
            </button>
          </div>

          <div class="admin-table admin-orders-table">
            <div class="admin-table-row admin-table-head">
              <span class="admin-order-number">订单号</span>
              <span class="admin-order-user-name">用户名</span>
              <span class="admin-order-user-id">用户ID</span>
              <span class="admin-order-homestay">民宿名称</span>
              <span class="admin-order-room-number">房间号</span>
              <span class="admin-order-room-type">房型名称</span>
              <span class="admin-order-date">入住日期</span>
              <span class="admin-order-date">退房日期</span>
              <span class="admin-order-amount">金额</span>
              <span class="admin-order-status">状态</span>
              <span class="admin-order-remark">客人备注</span>
              <span class="admin-order-actions">操作</span>
            </div>

            <div
              v-for="order in filteredAdminOrders"
              :key="order.id"
              class="admin-table-row"
            >
              <span class="admin-order-number">{{ order.orderNo }}</span>
              <span class="admin-order-user-name">{{ order.username || order.userName || '-' }}</span>
              <span class="admin-order-user-id">{{ order.userId }}</span>
              <span class="admin-order-homestay">{{ order.homestayName || '-' }}</span>
              <span class="admin-order-room-number">{{ order.roomNumber || '-' }}</span>
              <span class="admin-order-room-type">{{ order.roomTypeName || '-' }}</span>
              <span class="admin-order-date">{{ order.checkInDate }}</span>
              <span class="admin-order-date">{{ order.checkOutDate }}</span>
              <strong class="admin-order-amount">¥{{ order.totalPrice }}</strong>
              <span class="admin-order-status">{{ getOrderStatusText(order.status) }}</span>
              <span class="admin-order-remark" :class="{ 'admin-order-remark--empty': !order.remark }">
                {{ order.remark || (order.status === 'PENDING' ? '未填写客制化需求' : '-') }}
              </span>
              <div class="admin-order-actions">
                <button
                  v-if="order.status === 'PENDING'"
                  class="admin-action-btn admin-action-btn--primary"
                  @click="updateAdminOrderStatus(order, 'CONFIRMED')"
                >
                  确认订单
                </button>
                <button
                  v-if="order.status === 'CONFIRMED'"
                  class="admin-action-btn admin-action-btn--primary"
                  @click="updateAdminOrderStatus(order, 'COMPLETED')"
                >
                  完成订单
                </button>
                <button
                  v-if="order.status === 'PENDING' || order.status === 'CONFIRMED'"
                  class="admin-action-btn admin-action-btn--secondary"
                  @click="updateAdminOrderStatus(order, 'CANCELLED')"
                >
                  取消订单
                </button>
                <span v-if="order.status === 'COMPLETED' || order.status === 'CANCELLED'">-</span>
              </div>
            </div>
          </div>
        </section>
      </div>

      <!-- 我的订单 -->
      <div v-if="showOrders && !showAdmin" class="orders-page">

        <button class="back-btn" @click="closeOrders">
          ← 返回首页
        </button>

        <div class="orders-title">
          <h1>我的订单</h1>
          <span>共 {{ orders.length }} 笔订单</span>
        </div>

        <div v-if="orderMessage" class="message">
          {{ orderMessage }}
        </div>

        <div v-if="orders.length === 0" class="no-orders">
          <div class="empty-icon">📋</div>
          <h3>暂无订单</h3>

          <p>预订民宿后，订单会显示在这里</p>
        </div>

        <div
          v-for="order in orders"
          :key="order.id"
          class="order-card"
          @click="viewOrderDetail(order)"
        >
          <div class="order-header">
            <div>
              <span class="order-label">订单号</span>
              <strong>{{ order.orderNo }}</strong>
            </div>
            <span :class="[`order-status`, `status-${order.status.toLowerCase()}`]">{{ getOrderStatusText(order.status) }}</span>
          </div>

          <div class="order-body">
            <div class="order-row">
              <span>📅 入住日期</span>
              <strong>{{ order.checkInDate }}</strong>
            </div>

            <div class="order-row">
              <span>📅 退房日期</span>
              <strong>{{ order.checkOutDate }}</strong>
            </div>

            <div class="order-row">
              <span>👥 入住人数</span>
              <strong>{{ order.guestCount }} 人</strong>
            </div>

            <div class="order-row">
              <span>👤 联系人</span>
              <strong>{{ order.contactName }}</strong>
            </div>

            <div class="order-row">
              <span>📱 联系电话</span>
              <strong>{{ order.contactPhone }}</strong>
            </div>
          </div>

          <div
            v-if="order.status === 'PENDING'"
            class="refund-tip"
          >
            取消规则：入住前 72 小时内取消可能产生退款限制，具体以系统处理结果为准。
          </div>

          <div
            v-if="order.status === 'CANCELLED' || order.status === 'REFUNDED'"
            class="cancelled-tip"
          >
            此订单已取消
          </div>

          <div class="order-footer">
            <span>下单时间：{{ order.createTime }}</span>

            <div class="order-actions">
              <strong>¥{{ order.totalPrice }}</strong>

              <button
                v-if="order.status === 'PENDING'"
                class="cancel-order-btn"
                @click="cancelOrder(order)"
              >
                取消订单
              </button>
            </div>
          </div>
        </div>

      </div>

      <div v-else-if="showFavorites" class="orders-page favorites-page">
        <button class="back-btn" @click="closeFavorites">← 返回首页</button>
        <div class="orders-title"><h1>我的收藏</h1><span>共 {{ favoriteHomestays.length }} 家民宿</span></div>
        <div v-if="favoriteHomestays.length === 0" class="no-orders">
          <div class="empty-icon">♡</div><h3>还没有收藏民宿</h3><p>在民宿详情页点击“收藏民宿”即可保存心仪住处</p>
        </div>
        <div v-else class="homestay-list">
          <div v-for="item in favoriteHomestays" :key="item.id" class="homestay-card" @click="viewHomestay(item)">
            <div class="cover"><img :src="assetUrl(item.coverImage)" :alt="item.name"></div>
            <div class="homestay-info"><h3>{{ item.name }}</h3><p class="description">{{ getHomestaySummary(item) }}</p><p class="address">📍 {{ getHomestayAddress(item) }}</p><span class="price">¥{{ item.price }} <small>/晚</small></span></div>
          </div>
        </div>
      </div>

      <!-- 订单详情弹窗 -->
      <div
        v-if="selectedOrder"
        class="order-detail-mask"
        @click.self="closeOrderDetail"
      >
        <div class="order-detail">

          <div class="order-detail-header">
            <h2>订单详情</h2>
            <button @click="closeOrderDetail">×</button>
          </div>

          <div class="detail-status">
            {{ getOrderStatusText(selectedOrder.status) }}
          </div>

          <div class="detail-item">
            <span>订单号</span>
            <strong>{{ selectedOrder.orderNo }}</strong>
          </div>

          <div class="detail-item">
            <span>入住日期</span>
            <strong>{{ selectedOrder.checkInDate }}</strong>
          </div>

          <div class="detail-item">
            <span>退房日期</span>
            <strong>{{ selectedOrder.checkOutDate }}</strong>
          </div>

          <div class="detail-item">
            <span>入住人数</span>
            <strong>{{ selectedOrder.guestCount }} 人</strong>
          </div>

          <div class="detail-item">
            <span>房间编号</span>
            <strong>{{ selectedOrder.roomId }}</strong>
          </div>

          <div class="detail-item">
            <span>联系人</span>
            <strong>{{ selectedOrder.contactName }}</strong>
          </div>

          <div class="detail-item">
            <span>联系电话</span>
            <strong>{{ selectedOrder.contactPhone }}</strong>
          </div>

          <div class="detail-item">
            <span>备注</span>
            <strong>{{ selectedOrder.remark || '无' }}</strong>
          </div>

          <div class="detail-total">
            <span>订单总价</span>
            <strong>¥{{ selectedOrder.totalPrice }}</strong>
          </div>

        </div>
      </div>

      <!-- 民宿详情 -->
      <div v-if="selectedHomestay" class="detail-page">

        <button class="back-btn" @click="backHome">
          ← 返回民宿列表
        </button>

        <div class="detail-card">
          <div class="detail-cover">
            <img
              v-if="galleryImages.length"
              :src="galleryImages[galleryIndex]"
              alt="民宿图片"
            />

            <div v-else class="no-image">
              暂无图片
            </div>
            <div v-if="galleryImages.length > 1" class="gallery-thumbnails">
              <button v-for="(image, index) in galleryImages" :key="image" :class="{ active: galleryIndex === index }" @click="galleryIndex = index"><img :src="image" :alt="`${selectedHomestay.name} 图片 ${index + 1}`"></button>
            </div>
          </div>

          <div class="detail-info">
            <h1>{{ selectedHomestay.name }}</h1>

            <p>{{ selectedHomestay.description }}</p>

            <p>📍 {{ getHomestayAddress(selectedHomestay) }}</p>

            <div class="detail-price">
              ¥{{ selectedHomestay.price }} <small>/晚</small>
            </div>

            <div class="detail-score">
              ⭐ {{ selectedHomestay.score }}
            </div>
            <button class="favorite-btn" :class="{ active: isFavorite(selectedHomestay.id) }" @click="toggleFavorite">
              {{ isFavorite(selectedHomestay.id) ? '♥ 已收藏' : '♡ 收藏民宿' }}
            </button>
          </div>
        </div>

        <section class="stay-guide">
          <div class="stay-guide-intro">
            <span>YUNSU · STAY GUIDE</span>
            <h2>不只是住一晚</h2>
            <p>{{ getHomestayGuide(selectedHomestay).intro }}</p>
          </div>

          <div class="stay-guide-grid">
            <article class="stay-guide-item">
              <span class="stay-guide-icon">⌂</span>
              <div>
                <h3>房型特点</h3>
                <p>大床房、双床房与 2B2B 套房可选；每间均配备舒适寝具与独立卫浴。</p>
              </div>
            </article>
            <article class="stay-guide-item">
              <span class="stay-guide-icon">◎</span>
              <div>
                <h3>周边游玩</h3>
                <p>{{ getHomestayGuide(selectedHomestay).nearby }}</p>
              </div>
            </article>
            <article class="stay-guide-item">
              <span class="stay-guide-icon">✦</span>
              <div>
                <h3>民宿特色</h3>
                <p>{{ getHomestayGuide(selectedHomestay).feature }}</p>
              </div>
            </article>
            <article class="stay-guide-item stay-guide-service">
              <span class="stay-guide-icon">♡</span>
              <div>
                <h3>客制化服务</h3>
                <p>{{ getHomestayGuide(selectedHomestay).service }}</p>
              </div>
            </article>
          </div>
        </section>

        <div class="booking-card booking-panel availability-panel">
          <h2>选择入住日期</h2>

          <div class="date-row">
            <div>
              <label>入住日期</label>
              <input
                v-model="booking.checkInDate"
                type="date"
                @change="loadRoomTypeAvailability"
              />
            </div>

            <div>
              <label>退房日期</label>
              <input
                v-model="booking.checkOutDate"
                type="date"
                @change="loadRoomTypeAvailability"
              />
            </div>
          </div>

          <div class="message">{{ availabilityMessage }}</div>
        </div>

        <div class="room-section">
          <h2>房型选择</h2>

          <div class="room-list">
          <div
            v-for="room in roomTypes"
            :key="room.id"
            class="room-card"
            :class="{
              'room-card--disabled': !booking.checkInDate || !booking.checkOutDate || !room.availableRoomCount
            }"
            @click="selectRoomType(room)"
          >
            <img class="room-type-image" :src="roomTypeImage(room)" :alt="room.name">
            <div>
              <h3>{{ room.name }}</h3>

              <p>{{ room.description }}</p>

              <p>
                🛏 {{ room.bedType }}
               　👥 最多 {{ room.maxGuests }} 人
               　📐 {{ room.area }}㎡
              </p>

              <p class="room-availability">
                {{ booking.checkInDate && booking.checkOutDate
                  ? (room.availableRoomCount ? `剩余 ${room.availableRoomCount} 间可订` : '所选日期已订完')
                  : '请先选择日期查看库存' }}
              </p>
            </div>

            <div class="room-price">
              ¥{{ room.price }} <small>/晚</small>
            </div>
          </div>

          <div v-if="roomTypes.length === 0" class="no-room">
            暂无可用房型
          </div>
        </div>

        </div>

        <div v-if="showBooking" class="booking-card booking-panel">
          <h2>填写预订信息</h2>

          <p class="selected-room">
            已选择：{{ selectedRoomType?.name }}
          </p>

          <label>入住人数</label>
          <input
            v-model="booking.guestCount"
            type="number"
            min="1"
            :max="selectedRoomType?.maxGuests || 10"
          />

          <label>联系人</label>
          <input
            v-model="booking.contactName"
            placeholder="请输入联系人姓名"
          />

          <label>联系电话</label>
          <input
            v-model="booking.contactPhone"
            placeholder="请输入手机号"
          />

          <label>备注</label>
          <textarea
            v-model="booking.remark"
            placeholder="其他需求（选填）"
          ></textarea>

          <div class="booking-actions">
            <button class="booking-btn" @click="openPayment">
              确认并支付订金 ¥{{ depositAmount }}
            </button>

            <button
              class="cancel-booking-btn"
              @click="showBooking = false"
            >
              取消
            </button>
          </div>

          <div class="message">{{ bookingMessage }}</div>
        </div>

      </div>

      <!-- 民宿列表 -->
      <div v-else>

        <section class="hero">
          <h1>发现你的理想民宿</h1>
          <p>精选舒适民宿，让每一次旅行都值得期待</p>
        </section>

        <section v-if="recommendations.length" class="recommendation-section">
          <div class="recommendation-heading">
            <div>
              <span>SMART RECOMMENDATION</span>
              <h2>为你推荐</h2>
            </div>
            <p>结合你的浏览、收藏和预订偏好智能排序</p>
          </div>

          <div class="recommendation-list">
            <article
              v-for="item in recommendations"
              :key="item.homestay.id"
              class="recommendation-card"
              @click="viewHomestay(item.homestay)"
            >
              <img v-if="item.homestay.coverImage" :src="assetUrl(item.homestay.coverImage)" :alt="item.homestay.name">
              <div class="recommendation-content">
                <p class="recommendation-reason">✦ {{ item.reason }}</p>
                <h3>{{ item.homestay.name }}</h3>
                <p>📍 {{ getHomestayAddress(item.homestay) }}</p>
                <strong>¥{{ item.homestay.price }} <small>/晚</small></strong>
              </div>
            </article>
          </div>
        </section>

        <section class="homestay-section">
          <h2>热门民宿</h2>

          <div class="search-bar">
            <input
              v-model="searchKeyword"
              placeholder="搜索民宿名称或地址"
              @keyup.enter="filterHomestays"
            />

            <input
              v-model="maxPrice"
              type="number"
              min="0"
              placeholder="最高价格"
              @keyup.enter="filterHomestays"
            />

            <button @click="filterHomestays">搜索</button>
            <button class="reset-btn" @click="resetFilter">重置</button>
          </div>

          <div class="homestay-list">

            <div
              v-for="item in filteredHomestays"
              :key="item.id"
              class="homestay-card"
              @click="viewHomestay(item)"
            >
              <div class="cover">
                <img
                  v-if="item.coverImage"
                  :src="assetUrl(item.coverImage)"
                  alt="民宿图片"
                />

                <div v-else class="no-image">
                  暂无图片
                </div>
              </div>

              <div class="homestay-info">
                <h3>{{ item.name }}</h3>

                <p class="description">
                  {{ getHomestaySummary(item) }}
                </p>

                <p class="address">
                  📍 {{ getHomestayAddress(item) }}
                </p>

                <div class="bottom">
                  <span class="score">
                    ⭐ {{ item.score }}
                  </span>

                  <span class="price">
                    ¥{{ item.price }} <small>/晚</small>
                  </span>
                </div>
              </div>
            </div>

          </div>
        </section>

      </div>

    </main>

    <div v-if="showPayment" class="payment-mask" @click.self="!paying && (showPayment = false)">
      <section class="payment-dialog" role="dialog" aria-modal="true" aria-label="模拟支付订金">
        <button class="payment-close" :disabled="paying" @click="showPayment = false" aria-label="关闭">×</button>
        <span class="payment-tag">模拟支付 · 不会产生真实扣款</span>
        <h2>支付预订订金</h2>
        <p class="payment-stay">{{ selectedHomestay?.name }} · {{ selectedRoomType?.name }}</p>
        <div class="payment-summary">
          <span>房费 ¥{{ bookingTotal }}（{{ bookingNights }} 晚）</span>
          <strong>需支付订金 ¥{{ depositAmount }}</strong>
        </div>
        <div class="payment-qr" aria-label="模拟支付二维码">
          <i v-for="(cell, index) in paymentQrCells" :key="index" :class="{ 'payment-qr--dark': cell }"></i>
        </div>
        <p class="payment-tip">请使用任意支付工具扫描二维码（仅用于系统演示）</p>
        <p class="payment-no">支付单号：{{ paymentNo }}</p>
        <button class="payment-confirm" :disabled="paying" @click="submitBooking">
          {{ paying ? '正在确认支付…' : '我已完成支付' }}
        </button>
        <button class="payment-cancel" :disabled="paying" @click="showPayment = false">暂不支付</button>
      </section>
    </div>
  </div>
</template>
