export default defineAppConfig({
  pages: [
    'pages/index/index',
    'pages/growth/index',
    'pages/food/index',
    'pages/shop/index',
    'pages/mine/index',
    'pages/login/index',
    'pages/growth/record',
    'pages/growth/percentile',
    'pages/growth/height',
    'pages/food/detail',
    'pages/shop/detail',
    'pages/rebate/index',
    'pages/rebate/withdraw',
    'pages/baby/edit'
  ],
  window: {
    backgroundTextStyle: 'light',
    navigationBarBackgroundColor: '#FFFBF5',
    navigationBarTitleText: '芽芽成长',
    navigationBarTextStyle: 'black',
    backgroundColor: '#FFFBF5'
  },
  // 允许跳转的联盟小程序，需与后端 app.affiliate.mini-programs 配置保持一致
  navigateToMiniProgramAppIdList: [
    'wx91d27dbf599dff74',
    'wx32540bd863bff1f5'
  ],
  tabBar: {
    color: '#969A90',
    selectedColor: '#286448',
    backgroundColor: '#FFFFFF',
    borderStyle: 'white',
    list: [
      {
        pagePath: 'pages/index/index',
        text: '首页',
        iconPath: 'assets/tabbar/home-muted.png',
        selectedIconPath: 'assets/tabbar/home-green.png'
      },
      {
        pagePath: 'pages/growth/index',
        text: '成长',
        iconPath: 'assets/tabbar/growth-muted.png',
        selectedIconPath: 'assets/tabbar/growth-green.png'
      },
      {
        pagePath: 'pages/food/index',
        text: '辅食',
        iconPath: 'assets/tabbar/bowl-muted.png',
        selectedIconPath: 'assets/tabbar/bowl-green.png'
      },
      {
        pagePath: 'pages/shop/index',
        text: '好物',
        iconPath: 'assets/tabbar/bag-muted.png',
        selectedIconPath: 'assets/tabbar/bag-green.png'
      },
      {
        pagePath: 'pages/mine/index',
        text: '我的',
        iconPath: 'assets/tabbar/user-muted.png',
        selectedIconPath: 'assets/tabbar/user-green.png'
      }
    ]
  }
})
