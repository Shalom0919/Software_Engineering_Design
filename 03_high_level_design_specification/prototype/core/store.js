/* ==========================================================================
   Shared Reactive Domain Store (Synced across all 11 screens)
   Aligned with 设计基线决策.md (U1-U30) & 2026-12-03 baseline date
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});

  function esc(val) {
    return String(val == null ? '' : val)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  FC.esc = esc;

  const TODAY = '2026-12-03'; // 与原型的库存、账单和月报样例共用演示日期

  function expiryDate(purchaseDate, days) {
    if (!purchaseDate || !days) return '';
    return new Date(Date.parse(purchaseDate) + days * 86400000).toISOString().slice(0, 10);
  }

  function daysUntil(date) {
    return (Date.parse(date) - Date.parse(TODAY)) / 86400000;
  }

  function stockDates(purchaseDate, expireDate, zone) {
    const daysLeft = daysUntil(expireDate);
    const status = daysLeft < 0 ? 'OVERDUE' : daysLeft <= ZONES[zone].urgent ? 'URGENT'
      : daysLeft <= ZONES[zone].near ? 'NEAR' : 'NORMAL';
    return { purchaseDate, due: expireDate.slice(5), daysLeft, status };
  }

  const ZONES = {
    FRIDGE: { label: '冷藏', near: 3, urgent: 1 },
    FREEZER: { label: '冷冻', near: 7, urgent: 3 },
    AMBIENT: { label: '常温', near: 3, urgent: 1 }
  };

  const CATEGORIES = [
    { code: 'VEGETABLE', label: '蔬菜' },
    { code: 'FRUIT', label: '水果' },
    { code: 'MEAT', label: '肉类' },
    { code: 'SEAFOOD', label: '水产' },
    { code: 'EGG_DAIRY', label: '蛋奶' },
    { code: 'SOY', label: '豆制品' },
    { code: 'STAPLE', label: '主食' },
    { code: 'SEASONING', label: '调料' },
    { code: 'SNACK_DRINK', label: '零食饮品' },
    { code: 'OTHER_FOOD', label: '其他食材' }
  ];

  function createInitialData() {
    return {
      user: {
        nickname: '小鲜',
        username: 'freshchef_demo',
        people: 2,
        allergies: ['香菜', '花生'],
        remindTime: '09:00',
        wechatBound: true,
        hasPassword: true,
        pushQuota: 0,
        aiQuota: 8,
        aiLimit: 10,
        offlineMode: false
      },
      login: {
        mode: 'wx',
        fails: 0,
        wxTimeout: false,
        username: '',
        error: ''
      },
      fridge: {
        zone: 'ALL',
        query: '',
        selectedId: null,
        useQty: 1,
        useUnit: '',
        priceInput: '',
        undo: null
      },
      inventory: [
        { id: 1, name: '巴氏鲜奶', cat: 'EGG_DAIRY', zone: 'FRIDGE', qty: 1, unit: '盒', due: '12-04', status: 'URGENT', daysLeft: 1, price: 12.80 },
        { id: 2, name: '西兰花', cat: 'VEGETABLE', zone: 'FRIDGE', qty: 1, unit: '颗', due: '12-03', status: 'URGENT', daysLeft: 0, price: 6.50 },
        { id: 3, name: '鸡蛋', cat: 'EGG_DAIRY', zone: 'FRIDGE', qty: 13, unit: '个', due: '12-06', status: 'NEAR', daysLeft: 3, price: 18.00 },
        { id: 4, name: '冻虾仁', cat: 'SEAFOOD', zone: 'FREEZER', qty: 300, unit: '克', due: '12-09', status: 'NEAR', daysLeft: 6, price: 39.90 },
        { id: 5, name: '嫩豆腐', cat: 'SOY', zone: 'FRIDGE', qty: 1, unit: '盒', due: '12-08', status: 'NORMAL', daysLeft: 5, price: 4.50 },
        { id: 6, name: '五花肉', cat: 'MEAT', zone: 'FREEZER', qty: 500, unit: '克', due: '01-12', status: 'NORMAL', daysLeft: 40, price: 28.00 },
        { id: 7, name: '速冻水饺', cat: 'STAPLE', zone: 'FREEZER', qty: 1, unit: '袋', due: '02-01', status: 'NORMAL', daysLeft: 60, price: 22.90 },
        { id: 8, name: '大米', cat: 'STAPLE', zone: 'AMBIENT', qty: 5, unit: '千克', due: '04-02', status: 'NORMAL', daysLeft: 120, price: 0 },
        { id: 9, name: '生抽', cat: 'SEASONING', zone: 'AMBIENT', qty: 1, unit: '瓶', due: '08-20', status: 'NORMAL', daysLeft: 260, price: 9.90, seasoningLevel: 2, lastCheckedDays: 18 },
        { id: 12, name: '料酒', cat: 'SEASONING', zone: 'AMBIENT', qty: 1, unit: '瓶', due: '09-15', status: 'NORMAL', daysLeft: 286, price: 7.50, seasoningLevel: 1, lastCheckedDays: 21 },
        { id: 10, name: '番茄', cat: 'VEGETABLE', zone: 'FRIDGE', qty: 2, unit: '个', due: '12-01', status: 'OVERDUE', daysLeft: -2, price: 5.20 },
        { id: 11, name: '原味酸奶', cat: 'EGG_DAIRY', zone: 'FRIDGE', qty: 1, unit: '杯', due: '12-02', status: 'OVERDUE', daysLeft: -1, price: 3.50 }
      ],
      addItem: {
        name: '牛奶',
        cat: 'EGG_DAIRY',
        qty: '3000',
        unit: '毫升',
        price: '12.80',
        zone: 'FRIDGE',
        buyDate: '2026-11-30',
        dueDate: '2026-12-07',
        error: ''
      },
      preEntry: {
        source: 'GROCERY_ORDER',
        sourceLabel: '生鲜订单',
        purchaseDate: '2026-11-30',
        filteredCount: 2,
        orderTotal: 74.00,
        totalChecked: false,
        editingId: null,
        done: false,
        lastConfirm: null,
        items: [
          { id: 1, name: '五花肉', cat: 'MEAT', qty: 500, unit: '克', price: 28.00, type: 'FOOD', review: false, zone: 'FREEZER', shelfDays: 90, meta: '肉类 · 冷冻' },
          { id: 2, name: '番茄', cat: 'VEGETABLE', qty: 4, unit: '个', price: 9.60, type: 'FOOD', review: false, zone: 'FRIDGE', shelfDays: 7, meta: '蔬菜 · 冷藏' },
          { id: 3, name: '有机罗马生菜', cat: 'VEGETABLE', qty: 1, unit: '颗', price: 4.20, type: 'FOOD', review: true, zone: 'FRIDGE', shelfDays: null, meta: '未命中字典，请补填过期日' },
          { id: 4, name: '抽纸', cat: 'HOUSEHOLD', qty: 3, unit: '包', price: 15.90, type: 'NON_FOOD', review: false, zone: null, shelfDays: null, meta: '日用百货' },
          { id: 5, name: '洗洁精', cat: 'HOUSEHOLD', qty: 1, unit: '瓶', price: 12.50, type: 'NON_FOOD', review: false, zone: null, shelfDays: null, meta: '日用百货' }
        ]
      },
      tonight: {
        picked: [],
        pickerOpen: false
      },
      selectedRecipeId: 1,
      recipes: [
        {
          id: 1,
          name: '西兰花炒虾仁',
          art: 'broccoli_shrimp',
          source: 'OFFICIAL',
          sourceLabel: '官方菜谱',
          tags: ['快手菜', '家常菜'],
          time: 15,
          servings: 2,
          ingredients: [
            { name: '西兰花', qty: 1, unit: '颗', main: true },
            { name: '冻虾仁', qty: 200, unit: '克', main: true },
            { name: '蒜', qty: 3, unit: '瓣', main: true },
            { name: '盐', qty: 0, unit: '适量', main: false },
            { name: '食用油', qty: 0, unit: '适量', main: false }
          ],
          steps: [
            '虾仁解冻，用少许盐和淀粉抓匀；西兰花切小朵焯水 1 分钟。',
            '热锅凉油，蒜末炒香，下虾仁炒至变色盛出。',
            '下西兰花翻炒，倒回虾仁，加盐调味即可。'
          ]
        },
        {
          id: 2,
          name: '牛奶炖蛋',
          art: 'milk_egg',
          source: 'OFFICIAL',
          sourceLabel: '官方菜谱',
          tags: ['快手菜', '家常菜'],
          time: 20,
          servings: 2,
          ingredients: [
            { name: '巴氏鲜奶', qty: 1, unit: '盒', main: true },
            { name: '鸡蛋', qty: 2, unit: '个', main: true },
            { name: '白糖', qty: 15, unit: '克', main: true },
            { name: '淡奶油', qty: 30, unit: '毫升', main: true }
          ],
          steps: [
            '鸡蛋打散，加入白糖拌匀后倒入巴氏鲜奶与淡奶油。',
            '过筛去除气泡，盖保鲜膜扎小孔。',
            '水开后中火蒸 12 分钟，关火焖 2 分钟即可。'
          ]
        },
        {
          id: 3,
          name: '西兰花豆腐汤',
          art: 'tofu_soup',
          source: 'USER',
          sourceLabel: '用户投稿',
          tags: ['汤羹', '素菜'],
          time: 15,
          servings: 2,
          ingredients: [
            { name: '西兰花', qty: 1, unit: '颗', main: true },
            { name: '嫩豆腐', qty: 1, unit: '盒', main: true },
            { name: '虾皮', qty: 10, unit: '克', main: true },
            { name: '香油', qty: 1, unit: '勺', main: true },
            { name: '盐', qty: 0, unit: '适量', main: false }
          ],
          steps: [
            '嫩豆腐切小块，西兰花掰成小朵洗净。',
            '锅中加水烧开，下豆腐与虾皮煮 3 分钟。',
            '放入西兰花煮至断生，加盐与几滴香油即可。'
          ]
        },
        {
          id: 4,
          name: '番茄炒蛋',
          art: 'tomato_egg',
          source: 'OFFICIAL',
          sourceLabel: '官方菜谱',
          tags: ['快手菜', '下饭菜', '家常菜'],
          time: 10,
          servings: 2,
          ingredients: [
            { name: '番茄', qty: 2, unit: '个', main: true },
            { name: '鸡蛋', qty: 3, unit: '个', main: true },
            { name: '葱', qty: 1, unit: '根', main: true },
            { name: '盐', qty: 0, unit: '适量', main: false }
          ],
          steps: [
            '鸡蛋加少许盐打散；番茄去蒂切滚刀块。',
            '热油炒熟蛋液盛出；再下番茄炒出浓汁。',
            '倒回炒蛋翻匀，撒葱花出锅。'
          ]
        },
        {
          id: 5,
          name: '蚂蚁上树',
          art: 'ants_tree',
          source: 'OFFICIAL',
          sourceLabel: '官方菜谱',
          tags: ['下饭菜', '家常菜'],
          time: 20,
          servings: 2,
          ingredients: [
            { name: '红薯粉条', qty: 150, unit: '克', main: true },
            { name: '猪肉末', qty: 100, unit: '克', main: true },
            { name: '蒜', qty: 2, unit: '瓣', main: true },
            { name: '生抽', qty: 0, unit: '适量', main: false }
          ],
          steps: [
            '粉条温水泡软剪段；蒜切末。',
            '炒香猪肉末与蒜末，淋生抽调色。',
            '加水烧开下粉条煮至吸汁收干即可。'
          ]
        },
        {
          id: 6,
          name: '凉拌菠菜',
          art: 'spinach_salad',
          source: 'USER',
          sourceLabel: '用户投稿',
          tags: ['素菜', '快手菜'],
          time: 8,
          servings: 2,
          ingredients: [
            { name: '菠菜', qty: 300, unit: '克', main: true },
            { name: '蒜', qty: 2, unit: '瓣', main: true },
            { name: '生抽', qty: 0, unit: '适量', main: false },
            { name: '白芝麻', qty: 0, unit: '适量', main: false }
          ],
          steps: [
            '菠菜洗净焯水 30 秒，捞出过凉挤干。',
            '淋生抽、蒜末拌匀，撒白芝麻即可。'
          ]
        },
        {
          id: 7,
          name: '红烧肉',
          art: 'braised_pork',
          source: 'OFFICIAL',
          sourceLabel: '官方菜谱',
          tags: ['下饭菜', '家常菜'],
          time: 60,
          servings: 2,
          ingredients: [
            { name: '五花肉', qty: 500, unit: '克', main: true },
            { name: '生抽', qty: 0, unit: '适量', main: false },
            { name: '冰糖', qty: 20, unit: '克', main: true },
            { name: '八角', qty: 2, unit: '颗', main: true }
          ],
          steps: [
            '五花肉切方块焯水控干；小火炒糖色。',
            '下肉块煸出油脂，加生抽、八角与开水炖 45 分钟收汁。'
          ]
        }
      ],
      recipeView: {
        servings: 2,
        deductSheetOpen: false
      },
      aiChef: {
        batchIndex: 0,
        feedback: 'NONE',
        degraded: false,
        deductDishId: null,
        historyOpen: false,
        pickerOpen: false,
        selectedInputs: ['巴氏鲜奶', '西兰花', '鸡蛋', '冻虾仁'],
        extraInputs: [],
        maxTime: 20,
        batches: [
          [
            {
              id: 'ai-1', name: '奶香西兰花虾仁', art: 'creamy_shrimp', time: 20,
              steps: '虾仁解冻腌制；西兰花焯水；鲜奶加少许淀粉调成奶汁，与虾仁、西兰花同煮收汁。',
              miss: [{ name: '淀粉', qty: 15, unit: '克' }],
              use: [{ name: '巴氏鲜奶', qty: 1, unit: '盒' }, { name: '西兰花', qty: 1, unit: '颗' }, { name: '冻虾仁', qty: 200, unit: '克' }]
            },
            {
              id: 'ai-2', name: '牛奶蒸蛋', art: 'milk_egg', time: 15,
              steps: '鸡蛋 2 个打散，兑等量鲜奶过筛，盖保鲜膜中火蒸 12 分钟。',
              miss: [],
              use: [{ name: '鸡蛋', qty: 2, unit: '个' }, { name: '巴氏鲜奶', qty: 1, unit: '盒' }]
            }
          ],
          [
            {
              id: 'ai-3', name: '西兰花鸡蛋饼', art: 'egg_pancake', time: 15,
              steps: '西兰花切碎，与鸡蛋、少许面粉拌匀，小火煎至两面金黄。',
              miss: [{ name: '面粉', qty: 60, unit: '克' }],
              use: [{ name: '西兰花', qty: 1, unit: '颗' }, { name: '鸡蛋', qty: 2, unit: '个' }]
            },
            {
              id: 'ai-4', name: '鲜奶虾仁炖蛋', art: 'shrimp_custard', time: 20,
              steps: '蛋液兑鲜奶，铺上虾仁，蒸 12 分钟，出锅淋生抽。',
              miss: [],
              use: [{ name: '鸡蛋', qty: 3, unit: '个' }, { name: '巴氏鲜奶', qty: 1, unit: '盒' }, { name: '冻虾仁', qty: 100, unit: '克' }]
            }
          ]
        ],
        history: [
          { date: '12-03 18:10', input: '巴氏鲜奶、西兰花、鸡蛋、冻虾仁', dishes: ['奶香西兰花虾仁', '牛奶蒸蛋'], fb: 'NONE' },
          { date: '11-29 19:05', input: '五花肉、嫩豆腐', dishes: ['肉末烧豆腐', '家常豆腐煲'], fb: 'USEFUL' }
        ]
      },
      shopping: {
        items: [
          { id: 1, name: '番茄', cat: 'VEGETABLE', qty: 4, unit: '个', bought: true, sources: ['番茄炒蛋'] },
          { id: 2, name: '蒜', cat: 'VEGETABLE', qty: 50, unit: '克', zone: 'AMBIENT', shelfDays: 30, bought: true, sources: ['西兰花炒虾仁', '红烧肉'] },
          { id: 3, name: '牛奶', cat: 'EGG_DAIRY', qty: 4, unit: '升', bought: false, sourceText: '手动添加', shelfDays: 7, dailyRate: 0.25 },
          { id: 4, name: '菠菜', cat: 'VEGETABLE', qty: 500, unit: '克', bought: false, sourceText: '冰箱匹配缺料', adviceCat: 'VEG', adviceEnabled: true },
          { id: 5, name: '原味酸奶', cat: 'EGG_DAIRY', qty: 4, unit: '杯', bought: false, sourceText: '手动添加', adviceCat: 'DAIRY', adviceEnabled: false }
        ],
        addInput: '',
        addError: ''
      },
      discover: {
        cat: '全部',
        query: '',
        publishOpen: false
      },
      favorites: [
        { key: 'RECIPE:1', type: 'RECIPE', id: 1, name: '西兰花炒虾仁', meta: '官方菜谱 · 15 分钟', art: 'broccoli_shrimp', offline: false },
        { key: 'AI_DISH:ai-1', type: 'AI_DISH', id: 'ai-1', name: '奶香西兰花虾仁', meta: 'AI 创意菜谱独立快照 · 20 分钟', art: 'creamy_shrimp', offline: false },
        { key: 'RECIPE:99', type: 'RECIPE', id: 99, name: '网红脆皮五花肉', meta: '用户投稿 · 因内容违规已下架', art: 'braised_pork', offline: true }
      ],
      myPosts: [
        { id: 201, name: '番茄鸡蛋疙瘩汤', tag: '汤羹', servings: 2, status: 'PENDING', statusLabel: '待审核', time: '15 分钟', submittedAt: '12-02', rejectReason: '' },
        { id: 202, name: '西兰花豆腐汤', tag: '素菜', servings: 2, status: 'PUBLISHED', statusLabel: '已发布', time: '15 分钟', submittedAt: '11-26', rejectReason: '' },
        { id: 203, name: '快手秘制拌面', tag: '快手菜', servings: 2, status: 'REJECTED', statusLabel: '已驳回', time: '10 分钟', submittedAt: '11-20', rejectReason: '步骤过于简略，请补充调料用量与关键火候说明。' }
      ],
      favoritesView: {
        tab: 'FAV'
      },
      publishView: {
        tab: 'NEW',
        title: '',
        tag: '家常菜',
        servings: '2',
        ingredients: '红薯粉条 150 克\n猪肉末 100 克\n生抽 适量',
        steps: '1. 粉条温水泡软剪段；\n2. 炒香肉末淋生抽，加水下粉条煮至收汁。',
        error: ''
      },
      securityView: {
        error: ''
      },
      freshnessTips: [
        { id: 1, name: '西兰花', tip: '用保鲜袋装好竖放冷藏，3–5 天内吃完；焯水后可冷冻 1 个月。' },
        { id: 2, name: '巴氏鲜奶', tip: '开封后放冷藏内层并在 2 天内喝完，不要长期置于门架或常温放置。' },
        { id: 3, name: '番茄', tip: '成熟番茄放冷藏果蔬格可保存 5–7 天，避免与苹果同袋加速变软。' }
      ],
      me: {
        activeSheet: null
      },
      report: {
        month: 'NOV',
        drillType: null,
        drillCatCode: null,
        dailyLedger: [
          { date: '2026-11-28', food: 68.50, nonFood: 28.40, note: '生鲜订单（双轨分流）' },
          { date: '2026-11-24', food: 42.00, nonFood: 0.00, note: '菜市场手动入库' },
          { date: '2026-11-19', food: 95.60, nonFood: 45.00, note: '超市购物小票识别' },
          { date: '2026-11-12', food: 54.20, nonFood: 15.90, note: '生鲜订单（含抽纸）' }
        ],
        nonFoodItems: [
          { date: '2026-11-28', name: '抽纸 3 包', price: 15.90, src: '生鲜订单过滤' },
          { date: '2026-11-28', name: '洗洁精 1 瓶', price: 12.50, src: '生鲜订单过滤' },
          { date: '2026-11-19', name: '保鲜袋 + 厨房湿巾', price: 45.00, src: '购物小票过滤' },
          { date: '2026-11-12', name: '垃圾袋 2 卷', price: 15.90, src: '生鲜订单过滤' }
        ],
        catDetails: {
          VEG: { name: '蔬菜', buy: 620.00, waste: 161.20, pct: 26, topItems: ['菠菜（过期 3 次）', '有机生菜（过期 2 次）'] },
          DAIRY: { name: '蛋奶', buy: 540.00, waste: 124.20, pct: 23, topItems: ['原味酸奶（过期 3 次）', '巴氏鲜奶（过期 1 次）'] },
          FRUIT: { name: '水果', buy: 480.00, waste: 57.60, pct: 12, topItems: ['草莓（过期 2 次）'] },
          MEAT: { name: '肉类', buy: 760.00, waste: 60.80, pct: 8, topItems: ['冷鲜鸡胸肉（过期 1 次）'] }
        },
        nov: {
          title: '11 月 · 已归档',
          note: '11 月已于 12 月 1 日归档。之后补录的金额只改账单，不改这份月报。',
          score: 79.9,
          onTimePct: '82.0%',
          rescuePct: '75.0%',
          totalSpend: 5000.00,
          foodSpend: 3000.00,
          foodShare: '60.0%',
          nonFoodSpend: 2000.00,
          wasteSpend: 360.00,
          wasteShare: '12.0%',
          cats: [
            { code: 'VEG', name: '蔬菜', pct: 26 },
            { code: 'DAIRY', name: '蛋奶', pct: 23 },
            { code: 'FRUIT', name: '水果', pct: 12 },
            { code: 'MEAT', name: '肉类', pct: 8 }
          ]
        },
        dec: {
          title: '12 月 · 实时',
          note: '12 月实时快照，截至今天，入库、补录或丢弃操作会实时更新此处数据。',
          score: 86.6,
          onTimePct: '88.0%',
          rescuePct: '83.3%',
          foodSpend: 820.00,
          nonFoodSpend: 440.00,
          wasteSpend: 56.00,
          cats: [
            { code: 'VEG', name: '蔬菜', pct: 14 },
            { code: 'DAIRY', name: '蛋奶', pct: 9 },
            { code: 'FRUIT', name: '水果', pct: 6 },
            { code: 'MEAT', name: '肉类', pct: 0 }
          ]
        },
        advices: {
          VEG: { catCode: 'VEG', catName: '蔬菜', wastePct: 26, reason: '浪费 26%，菠菜、生菜丢得最多', status: 'APPLIED' },
          DAIRY: { catCode: 'DAIRY', catName: '蛋奶', wastePct: 23, reason: '浪费 23%，酸奶常过期', status: 'SUGGESTED' }
        }
      },
      ui: {
        toast: '',
        undoMsg: '',
        undoTarget: null
      }
    };
  }

  const UNIT_CONVERSION = {
    '克': { group: 'WEIGHT', factor: 1, small: '克', units: ['克', '斤', '千克'], presets: [50, 100, 250, 500] },
    'g': { group: 'WEIGHT', factor: 1, small: '克', units: ['克', '斤', '千克'], presets: [50, 100, 250, 500] },
    '斤': { group: 'WEIGHT', factor: 500, small: '克', units: ['克', '斤', '千克'], presets: [50, 100, 250, 500] },
    '千克': { group: 'WEIGHT', factor: 1000, small: '克', units: ['克', '斤', '千克'], presets: [50, 100, 250, 500] },
    'kg': { group: 'WEIGHT', factor: 1000, small: '克', units: ['克', '斤', '千克'], presets: [50, 100, 250, 500] },
    '毫升': { group: 'VOLUME', factor: 1, small: '毫升', units: ['毫升', '升'], presets: [100, 200, 250, 500] },
    'ml': { group: 'VOLUME', factor: 1, small: '毫升', units: ['毫升', '升'], presets: [100, 200, 250, 500] },
    '升': { group: 'VOLUME', factor: 1000, small: '毫升', units: ['毫升', '升'], presets: [100, 200, 250, 500] },
    'L': { group: 'VOLUME', factor: 1000, small: '毫升', units: ['毫升', '升'], presets: [100, 200, 250, 500] }
  };

  function toItemUnit(qty, fromUnit, itemUnit) {
    if (fromUnit === itemUnit) return qty;
    const f1 = UNIT_CONVERSION[fromUnit];
    const f2 = UNIT_CONVERSION[itemUnit];
    if (f1 && f2 && f1.group === f2.group) {
      return +(qty * f1.factor / f2.factor).toFixed(4);
    }
    return qty;
  }

  function recordSpend(date, food, nonFood, note) {
    if (!food && !nonFood) return;
    const report = data.report;
    // 已归档的 11 月只更新账单明细，12 月实时报告跟随支出变化。
    if (date.slice(0, 7) === TODAY.slice(0, 7)) {
      report.dec.foodSpend = +(report.dec.foodSpend + food).toFixed(2);
      report.dec.nonFoodSpend = +(report.dec.nonFoodSpend + nonFood).toFixed(2);
    }
    const day = report.dailyLedger.find(function (row) { return row.date === date; });
    if (day) {
      day.food = +(day.food + food).toFixed(2);
      day.nonFood = +(day.nonFood + nonFood).toFixed(2);
    } else {
      report.dailyLedger.unshift({ date, food, nonFood, note });
    }
  }

  let data = createInitialData();
  let toastTimer = null;

  const Store = {
    TODAY: TODAY,
    expiryDate: expiryDate,
    daysUntil: daysUntil,
    ZONES: ZONES,
    CATEGORIES: CATEGORIES,
    UNIT_CONVERSION: UNIT_CONVERSION,
    toItemUnit: toItemUnit,
    getState: function () { return data; },

    reset: function () {
      data = createInitialData();
      clearTimeout(toastTimer);
      FC.App && FC.App.render(true);
      this.toast('已重置为初始演示数据');
    },

    toast: function (msg) {
      data.ui.toast = msg;
      clearTimeout(toastTimer);
      FC.App && FC.App.render(false);
      toastTimer = setTimeout(function () {
        data.ui.toast = '';
        FC.App && FC.App.render(false);
      }, 2200);
    },

    // ---- Fridge & Inventory ----
    setZone: function (zone) {
      data.fridge.zone = zone;
      FC.App.render(false);
    },

    openItemSheet: function (id) {
      const it = data.inventory.find(function (x) { return x.id === id; });
      if (!it) return;
      data.fridge.selectedId = id;
      const conv = UNIT_CONVERSION[it.unit];
      if (conv) {
        // 大单位自动切换至小单位（如 千克/斤 -> 克，升 -> 毫升）
        data.fridge.useUnit = conv.small;
        const maxSmall = +(it.qty * conv.factor).toFixed(2);
        data.fridge.useQty = Math.min(maxSmall, conv.group === 'WEIGHT' ? 100 : 200);
      } else {
        data.fridge.useUnit = it.unit;
        data.fridge.useQty = it.qty <= 1 ? +(it.qty * 0.5).toFixed(2) : 1;
      }
      data.fridge.priceInput = it.price > 0 ? it.price.toFixed(2) : '';
      FC.App.render(false);
    },

    closeItemSheet: function () {
      data.fridge.selectedId = null;
      FC.App.render(false);
    },

    setUseUnit: function (unit) {
      const it = data.inventory.find(function (x) { return x.id === data.fridge.selectedId; });
      if (!it) return;
      const prevUnit = data.fridge.useUnit || it.unit;
      const converted = toItemUnit(data.fridge.useQty, prevUnit, unit);
      const maxInUnit = toItemUnit(it.qty, it.unit, unit);
      data.fridge.useUnit = unit;
      data.fridge.useQty = Math.max(0.01, Math.min(maxInUnit, +converted.toFixed(2)));
      FC.App.render(false);
    },

    setUseQty: function (val) {
      const it = data.inventory.find(function (x) { return x.id === data.fridge.selectedId; });
      if (!it) return;
      const u = data.fridge.useUnit || it.unit;
      const maxInUnit = toItemUnit(it.qty, it.unit, u);
      const n = parseFloat(val);
      if (isNaN(n) || n <= 0) return;
      data.fridge.useQty = Math.min(maxInUnit, +n.toFixed(2));
      FC.App.render(false);
    },

    setUseRatio: function (ratio) {
      const it = data.inventory.find(function (x) { return x.id === data.fridge.selectedId; });
      if (!it) return;
      data.fridge.useUnit = it.unit;
      data.fridge.useQty = Math.max(0.01, +(it.qty * ratio).toFixed(2));
      FC.App.render(false);
    },

    stepUseQty: function (delta) {
      const it = data.inventory.find(function (x) { return x.id === data.fridge.selectedId; });
      if (!it) return;
      const u = data.fridge.useUnit || it.unit;
      const conv = UNIT_CONVERSION[u];
      const maxInUnit = toItemUnit(it.qty, it.unit, u);
      let step = 1;
      if (conv) {
        step = conv.factor === 1 ? 50 : 0.25;
      } else if (it.qty <= 2) {
        step = 0.25;
      }
      const next = +(data.fridge.useQty + delta * step).toFixed(2);
      data.fridge.useQty = Math.max(step, Math.min(maxInUnit, next));
      FC.App.render(false);
    },

    saveItemPrice: function (rawPrice) {
      const it = data.inventory.find(function (x) { return x.id === data.fridge.selectedId; });
      const val = parseFloat(rawPrice);
      if (!it || isNaN(val) || val < 0) return;
      const diff = val - it.price;
      it.price = val;
      recordSpend(it.purchaseDate || TODAY, diff, 0, '补录金额');
      this.toast('已按购买日更新食品账单');
    },

    consumeSelected: function () {
      const id = data.fridge.selectedId;
      const it = data.inventory.find(function (x) { return x.id === id; });
      if (!it) return;
      const useUnit = data.fridge.useUnit || it.unit;
      const deductInItemUnit = toItemUnit(data.fridge.useQty, useUnit, it.unit);
      if (deductInItemUnit > it.qty + 0.0001) {
        this.toast('扣减量超过当前余量，请调整数量');
        return;
      }
      const snapshot = JSON.parse(JSON.stringify({ inventory: data.inventory, dec: data.report.dec }));
      let msg;
      if (deductInItemUnit >= it.qty - 0.0001) {
        data.inventory = data.inventory.filter(function (x) { return x.id !== id; });
        msg = '已用完 ' + it.name + '，记入消耗流水';
      } else {
        it.qty = +(it.qty - deductInItemUnit).toFixed(2);
        msg = it.name + ' 已扣减 ' + data.fridge.useQty + ' ' + useUnit + '，还剩 ' + it.qty + ' ' + it.unit;
      }
      data.fridge.selectedId = null;
      data.fridge.undo = snapshot;
      data.ui.undoMsg = msg;
      FC.App.render(false);
    },

    finishSelected: function () {
      const id = data.fridge.selectedId;
      const it = data.inventory.find(function (x) { return x.id === id; });
      if (!it) return;
      const snapshot = JSON.parse(JSON.stringify({ inventory: data.inventory, dec: data.report.dec }));
      data.inventory = data.inventory.filter(function (x) { return x.id !== id; });
      data.fridge.selectedId = null;
      data.fridge.undo = snapshot;
      data.ui.undoMsg = '已用完 ' + it.name + '，记入消耗流水';
      FC.App.render(false);
    },

    discardSelected: function () {
      const id = data.fridge.selectedId;
      const it = data.inventory.find(function (x) { return x.id === id; });
      if (!it) return;
      const snapshot = JSON.parse(JSON.stringify({ inventory: data.inventory, dec: data.report.dec }));
      data.inventory = data.inventory.filter(function (x) { return x.id !== id; });
      data.report.dec.wasteSpend = +(data.report.dec.wasteSpend + (it.price || 0)).toFixed(2);
      data.fridge.selectedId = null;
      data.fridge.undo = snapshot;
      data.ui.undoMsg = '已丢弃 ' + it.name + '，计入 12 月损耗';
      FC.App.render(false);
    },

    undoFridge: function () {
      if (!data.fridge.undo) return;
      data.inventory = data.fridge.undo.inventory;
      data.report.dec = data.fridge.undo.dec;
      data.fridge.undo = null;
      data.ui.undoMsg = '';
      this.toast('已撤销上次库存操作');
    },

    dismissUndo: function () {
      data.fridge.undo = null;
      data.ui.undoMsg = '';
      FC.App.render(false);
    },

    // ---- AddItem ----
    fillScanSample: function () {
      data.preEntry = {
        source: 'BARCODE', sourceLabel: '扫码建批', purchaseDate: TODAY,
        filteredCount: 0, orderTotal: null, totalChecked: false,
        items: [{ id: 1, name: '牛奶', cat: 'EGG_DAIRY', qty: 1000, unit: '毫升',
          price: 12.50, type: 'FOOD', review: false, zone: 'FRIDGE', shelfDays: 7, meta: '蛋奶 · 冷藏' }]
      };
      FC.App.go('PreEntry', true);
    },

    submitAddItem: function (fields) {
      const name = (fields.name || '').trim();
      const qty = parseFloat(fields.qty);
      const price = fields.price === '' ? 0 : parseFloat(fields.price);
      if (!name) {
        data.addItem.error = '请输入食材名称，例如：巴氏鲜奶';
        FC.App.render(false);
        return false;
      }
      if (isNaN(qty) || qty <= 0) {
        data.addItem.error = '请输入大于 0 的数量';
        FC.App.render(false);
        return false;
      }
      if (!fields.buyDate || fields.buyDate > TODAY || !fields.dueDate || fields.dueDate <= fields.buyDate) {
        data.addItem.error = '购买日不能晚于今天，过期日须晚于购买日';
        FC.App.render(false);
        return false;
      }
      const nextId = data.inventory.reduce(function (m, x) { return Math.max(m, x.id); }, 0) + 1;
      data.inventory.unshift({
        id: nextId,
        name: name,
        cat: fields.cat || 'OTHER_FOOD',
        zone: data.addItem.zone,
        qty: qty,
        unit: fields.unit || '盒',
        ...stockDates(fields.buyDate, fields.dueDate, data.addItem.zone),
        price: isNaN(price) ? 0 : price
      });
      if (!isNaN(price) && price > 0) {
        recordSpend(fields.buyDate, price, 0, '手动入库');
      }
      data.addItem.error = '';
      FC.App.go('Main', true);
      this.toast('已入库：' + name);
      return true;
    },

    // ---- PreEntry ----
    togglePreEntryType: function (id) {
      const item = data.preEntry.items.find(function (x) { return x.id === id; });
      if (!item) return;
      item.type = item.type === 'FOOD' ? 'NON_FOOD' : 'FOOD';
      if (item.type === 'FOOD' && !item.zone) {
        item.zone = 'FRIDGE';
        item.review = true;
        item.meta = '请核对品类与过期日';
      }
      FC.App.render(false);
    },

    approvePreEntryItem: function (id) {
      const item = data.preEntry.items.find(function (x) { return x.id === id; });
      if (!item) return;
      if (item.type === 'FOOD' && (!item.zone || !(item.expireDate || item.shelfDays))) {
        data.preEntry.editingId = id;
      } else {
        item.review = false;
      }
      FC.App.render(false);
    },

    toggleTotalChecked: function () {
      data.preEntry.totalChecked = !data.preEntry.totalChecked;
      FC.App.render(false);
    },

    confirmPreEntry: function () {
      const pe = data.preEntry;
      if (pe.lastConfirm) {
        pe.done = true;
        FC.App.render(false);
        return;
      }
      const foods = pe.items.filter(function (x) { return x.type === 'FOOD'; });
      const nonFoods = pe.items.filter(function (x) { return x.type === 'NON_FOOD'; });
      const foodSum = foods.reduce(function (a, x) { return a + x.price; }, 0);
      const nonSum = nonFoods.reduce(function (a, x) { return a + x.price; }, 0);

      let maxId = data.inventory.reduce(function (m, x) { return Math.max(m, x.id); }, 0);
      foods.forEach(function (f) {
        maxId += 1;
        const due = f.expireDate || expiryDate(pe.purchaseDate, f.shelfDays);
        data.inventory.push({
          id: maxId,
          name: f.name,
          cat: f.cat === 'HOUSEHOLD' ? 'OTHER_FOOD' : f.cat,
          zone: f.zone || 'FRIDGE',
          qty: f.qty,
          unit: f.unit,
          ...stockDates(pe.purchaseDate, due, f.zone),
          price: f.price
        });
      });

      recordSpend(pe.purchaseDate, foodSum, nonSum, pe.sourceLabel);
      nonFoods.forEach(function (it) {
        data.report.nonFoodItems.unshift({ date: pe.purchaseDate, name: it.name + ' ' + it.qty + ' ' + it.unit,
          price: it.price, src: pe.sourceLabel });
      });
      if (pe.source === 'SHOPPING_LIST') {
        const confirmed = new Set(pe.items.map(function (it) { return it.shoppingItemId; }));
        data.shopping.items = data.shopping.items.filter(function (x) { return !confirmed.has(x.id); });
      }

      pe.done = true;
      pe.lastConfirm = {
        foodCount: foods.length,
        nonCount: nonFoods.length,
        foodSum: foodSum.toFixed(2),
        nonSum: nonSum.toFixed(2)
      };
      FC.App.render(false);
    },

    closePreEntryDone: function () {
      data.preEntry.done = false;
      FC.App.render(false);
    },

    // ---- Tonight & Recipes ----
    toggleTonightChip: function (name) {
      const p = data.tonight.picked;
      const idx = p.indexOf(name);
      if (idx > -1) p.splice(idx, 1);
      else p.push(name);
      FC.App.render(false);
    },

    clearTonightChips: function () {
      data.tonight.picked = [];
      FC.App.render(false);
    },

    sendPickedToAi: function () {
      if (data.tonight.picked.length > 0) {
        data.aiChef.selectedInputs = data.tonight.picked.slice();
      }
      FC.App.go('AiChef', true);
    },

    openRecipe: function (id) {
      data.selectedRecipeId = id;
      data.recipeView.servings = data.user.people;
      data.recipeView.deductSheetOpen = false;
      FC.App.go('Recipe', true);
    },

    stepRecipeServings: function (delta) {
      data.recipeView.servings = Math.max(1, Math.min(10, data.recipeView.servings + delta));
      FC.App.render(false);
    },

    toggleFavoriteRecipe: function (recipeId) {
      const r = data.recipes.find(function (x) { return x.id === recipeId; });
      if (!r) return;
      const key = 'RECIPE:' + recipeId;
      const idx = data.favorites.findIndex(function (f) { return f.key === key; });
      if (idx > -1) {
        data.favorites.splice(idx, 1);
        this.toast('已取消收藏');
      } else {
        data.favorites.unshift({
          key: key, type: 'RECIPE', id: recipeId,
          name: r.name, meta: r.sourceLabel + ' · ' + r.time + ' 分钟', art: r.art
        });
        this.toast('已收藏到“我的收藏”');
      }
    },

    isFavorited: function (key) {
      return data.favorites.some(function (f) { return f.key === key; });
    },

    addMissingToShopping: function (list, sourceTitle) {
      if (!list || !list.length) {
        this.toast('冰箱食材齐全，无需加入采购清单');
        return;
      }
      let addedNames = [];
      list.forEach(function (ing) {
        const existing = data.shopping.items.find(function (s) { return s.name === ing.name && s.unit === ing.unit; });
        if (existing) {
          existing.qty = +(existing.qty + ing.qty).toFixed(1);
          if (existing.sources && existing.sources.indexOf(sourceTitle) === -1) {
            existing.sources.push(sourceTitle);
          }
        } else {
          const nextId = data.shopping.items.reduce(function (m, x) { return Math.max(m, x.id); }, 0) + 1;
          data.shopping.items.push({
            id: nextId,
            name: ing.name,
            cat: 'OTHER_FOOD',
            qty: ing.qty,
            unit: ing.unit,
            bought: false,
            sources: [sourceTitle]
          });
        }
        addedNames.push(ing.name + ' ' + ing.qty + ' ' + ing.unit);
      });
      this.toast('已加入清单：' + addedNames.join('、'));
    },

    deductInventoryByList: function (itemsToDeduct, label) {
      itemsToDeduct.forEach(function (d) {
        const inv = data.inventory.find(function (x) { return x.name === d.name && x.status !== 'OVERDUE'; });
        if (!inv) return;
        if (d.unit === inv.unit) {
          inv.qty = +(inv.qty - d.qty).toFixed(1);
          if (inv.qty <= 0) {
            data.inventory = data.inventory.filter(function (x) { return x.id !== inv.id; });
          }
        } else {
          data.inventory = data.inventory.filter(function (x) { return x.id !== inv.id; });
        }
      });
      data.recipeView.deductSheetOpen = false;
      data.aiChef.deductDishId = null;
      this.toast('已按「' + label + '」扣减库存');
    },

    // ---- AI Chef ----
    refreshAiBatch: function () {
      if (data.user.aiQuota <= 0) return;
      data.user.aiQuota -= 1;
      data.aiChef.batchIndex = (data.aiChef.batchIndex + 1) % data.aiChef.batches.length;
      data.aiChef.feedback = 'NONE';
      data.aiChef.degraded = false;
      const batch = data.aiChef.batches[data.aiChef.batchIndex];
      data.aiChef.history.unshift({
        date: '12-03 刚刚',
        input: '巴氏鲜奶、西兰花、鸡蛋、冻虾仁',
        dishes: batch.map(function (d) { return d.name; }),
        fb: 'NONE'
      });
      this.toast('已生成新一轮配菜方案（剩余 ' + data.user.aiQuota + ' 次）');
    },

    toggleAiDegraded: function () {
      data.aiChef.degraded = !data.aiChef.degraded;
      FC.App.render(false);
    },

    favoriteAiDish: function (dishId) {
      const batch = data.aiChef.batches[data.aiChef.batchIndex];
      const d = batch.find(function (x) { return x.id === dishId; });
      if (!d) return;
      const key = 'AI_DISH:' + d.id;
      const idx = data.favorites.findIndex(function (f) { return f.key === key; });
      if (idx > -1) {
        data.favorites.splice(idx, 1);
        this.toast('已取消收藏该 AI 菜品');
      } else {
        data.favorites.unshift({
          key: key, type: 'AI_DISH', id: d.id,
          name: d.name, meta: 'AI 创意菜谱快照 · ' + d.time + ' 分钟', art: d.art
        });
        this.toast('已保存 AI 菜品快照到“我的收藏”');
      }
    },

    // ---- Shopping ----
    setPeople: function (n) {
      data.user.people = Math.max(1, Math.min(10, n));
      FC.App.render(false);
    },

    toggleBought: function (id) {
      const it = data.shopping.items.find(function (x) { return x.id === id; });
      if (!it) return;
      it.bought = !it.bought;
      FC.App.render(false);
    },

    toggleItemAdvice: function (id) {
      const it = data.shopping.items.find(function (x) { return x.id === id; });
      if (!it) return;
      it.adviceEnabled = !it.adviceEnabled;
      FC.App.render(false);
    },

    addShoppingQuick: function (rawText) {
      const val = (rawText || '').trim();
      const m = /^\s*([^\s\d]+)\s*(\d+(?:\.\d+)?)?\s*(\S*)\s*$/.exec(val);
      if (!m) {
        data.shopping.addError = '请输入食材和数量，例如：葱 1 把';
        FC.App.render(false);
        return false;
      }
      const name = m[1];
      const qty = m[2] ? Number(m[2]) : 1;
      const unit = m[3] || '份';
      const existing = data.shopping.items.find(function (x) { return x.name === name && x.unit === unit; });
      if (existing) {
        existing.qty = +(existing.qty + qty).toFixed(1);
      } else {
        const nextId = data.shopping.items.reduce(function (mx, x) { return Math.max(mx, x.id); }, 0) + 1;
        data.shopping.items.push({
          id: nextId, name: name, cat: 'OTHER_FOOD', qty: qty, unit: unit, bought: false, sourceText: '手动添加'
        });
      }
      data.shopping.addInput = '';
      data.shopping.addError = '';
      this.toast('已添加：' + name + ' ' + qty + ' ' + unit);
      return true;
    },

    transferBoughtToPreEntry: function () {
      const bought = data.shopping.items.filter(function (x) { return x.bought; });
      if (!bought.length) return;
      data.preEntry = {
        source: 'SHOPPING_LIST',
        sourceLabel: '采购清单转入',
        purchaseDate: TODAY,
        filteredCount: 0,
        orderTotal: null,
        totalChecked: true,
        done: false,
        lastConfirm: null,
        items: bought.map(function (b, idx) {
          return {
            id: idx + 1,
            shoppingItemId: b.id,
            name: b.name,
            cat: b.cat || 'VEGETABLE',
            qty: b.qty,
            unit: b.unit,
            price: 0,
            type: 'FOOD',
            review: false,
            zone: b.zone || 'FRIDGE',
            shelfDays: b.shelfDays || (b.name === '番茄' ? 7 : 5),
            meta: '采购清单 · ' + ZONES[b.zone || 'FRIDGE'].label
          };
        })
      };
      FC.App.go('PreEntry', true);
    },

    // ---- Report & Advice Sync (U22) ----
    setReportMonth: function (m) {
      data.report.month = m;
      FC.App.render(false);
    },

    setAdviceStatus: function (catCode, status) {
      const adv = data.report.advices[catCode];
      if (!adv) return;
      adv.status = status;
      data.shopping.items.forEach(function (it) {
        if (it.adviceCat === catCode) {
          it.adviceEnabled = (status === 'APPLIED');
        }
      });
      this.toast(status === 'APPLIED' ? '已应用减量建议，采购清单将自动减量 20%' : '已忽略该品类减量建议');
    },

    // ---- Discover ----
    publishRecipe: function (title, time, tag) {
      const clean = (title || '').trim();
      if (!clean) return false;
      data.myPosts.unshift({
        id: Date.now(),
        name: clean,
        status: 'PENDING',
        statusLabel: '待审核',
        time: (parseInt(time, 10) || 15) + ' 分钟',
        submittedAt: '12-03'
      });
      data.discover.publishOpen = false;
      this.toast('已提交《' + clean + '》，内容管理员审核后公开');
      return true;
    },

    // ---- Me ----
    grantPushQuota: function () {
      data.user.pushQuota += 1;
      this.toast('授权成功，剩余微信提醒 ' + data.user.pushQuota + ' 次');
    },

    // ---- Seasoning, PreEntry Edit/Delete, AiChef Inputs, Shopping Stepper & Subpages ----
    setSeasoningLevel: function (id, level) {
      const it = data.inventory.find(function (x) { return x.id === id; });
      if (!it) return;
      const labels = ['已用完', '快没了', '约剩一半', '充足'];
      const snapshot = JSON.parse(JSON.stringify({ inventory: data.inventory, dec: data.report.dec }));
      it.lastCheckedDays = 0;
      if (level === 0) {
        data.inventory = data.inventory.filter(function (x) { return x.id !== id; });
        data.ui.undoMsg = it.name + '已标记用完，可一键补货';
      } else {
        it.seasoningLevel = level;
        data.ui.undoMsg = it.name + '余量已更新为「' + labels[level] + '」';
      }
      data.fridge.selectedId = null;
      data.fridge.undo = snapshot;
      FC.App.render(false);
    },

    deletePreEntryItem: function (id) {
      data.preEntry.items = data.preEntry.items.filter(function (x) { return x.id !== id; });
      this.toast('已删除该预录入条目');
    },

    savePreEntryEdit: function (id, fields) {
      const it = data.preEntry.items.find(function (x) { return x.id === id; });
      if (!it) return;
      const pe = data.preEntry;
      const date = pe.purchaseDate || fields.purchaseDate;
      if (!date || date > TODAY) return this.toast('请填写不晚于今天的购买日');
      const due = fields.expireDate || expiryDate(date, it.shelfDays);
      if (it.type === 'FOOD' && due <= date) {
        return this.toast('过期日须晚于购买日');
      }
      pe.purchaseDate = date;
      it.name = (fields.name || it.name).trim();
      it.cat = fields.cat || it.cat;
      const q = parseFloat(fields.qty);
      if (!isNaN(q) && q > 0) it.qty = q;
      if (fields.unit) it.unit = fields.unit;
      const p = parseFloat(fields.price);
      if (!isNaN(p) && p >= 0) it.price = p;
      if (it.type === 'FOOD') {
        it.zone = fields.zone;
        it.expireDate = due;
        const cat = CATEGORIES.find(function (c) { return c.code === it.cat; });
        it.meta = (cat ? cat.label : '食材') + ' · ' + ZONES[it.zone].label;
      }
      it.review = false;
      data.preEntry.editingId = null;
      this.toast('已更新「' + it.name + '」');
    },

    toggleAiInput: function (name) {
      const arr = data.aiChef.selectedInputs;
      const idx = arr.indexOf(name);
      if (idx > -1) arr.splice(idx, 1);
      else arr.push(name);
      FC.App.render(false);
    },

    addAiExtra: function (raw) {
      const v = (raw || '').trim();
      if (!v) return;
      if (data.aiChef.extraInputs.indexOf(v) === -1) data.aiChef.extraInputs.push(v);
      this.toast('已加入临时食材：' + v);
    },

    removeAiExtra: function (name) {
      data.aiChef.extraInputs = data.aiChef.extraInputs.filter(function (x) { return x !== name; });
      FC.App.render(false);
    },

    stepShoppingQty: function (id, delta) {
      const it = data.shopping.items.find(function (x) { return x.id === id; });
      if (!it) return;
      const step = it.qty >= 50 ? 50 : 1;
      it.qty = Math.max(step, +(it.qty + delta * step).toFixed(1));
      FC.App.render(false);
    },

    removeShoppingItem: function (id) {
      const it = data.shopping.items.find(function (x) { return x.id === id; });
      data.shopping.items = data.shopping.items.filter(function (x) { return x.id !== id; });
      this.toast(it ? '已移除 ' + it.name : '已移除采购条目');
    },

    removeFavorite: function (key) {
      data.favorites = data.favorites.filter(function (f) { return f.key !== key; });
      this.toast('已取消收藏');
    },

    deleteAiHistory: function (idx) {
      data.aiChef.history.splice(idx, 1);
      this.toast('已删除该条 AI 历史（不影响已收藏菜品快照）');
    },

    savePreferences: function (fields) {
      const nick = (fields.nickname || '').trim();
      if (nick.length < 2 || nick.length > 12) {
        this.toast('昵称长度需为 2 至 12 字');
        return false;
      }
      data.user.nickname = nick;
      data.user.remindTime = fields.remindTime || data.user.remindTime;
      data.user.allergies = fields.allergies || [];
      this.toast('已保存居家人数与饮食偏好');
      return true;
    },

    toggleWechatBind: function () {
      if (data.user.wechatBound && !data.user.hasPassword) {
        this.toast('请先设置登录密码后再解绑微信，避免无法登录');
        return;
      }
      data.user.wechatBound = !data.user.wechatBound;
      this.toast(data.user.wechatBound ? '已绑定微信快捷登录（已写入审计日志）' : '已解绑微信（已写入审计日志）');
    },

    savePassword: function (username, pwd) {
      const u = (username || '').trim();
      if (u.length < 4 || u.length > 16) {
        data.securityView.error = '用户名需为 4 至 16 位字母、数字或下划线';
        FC.App.render(false);
        return false;
      }
      if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,20}$/.test(pwd || '')) {
        data.securityView.error = '密码需 8 至 20 位且同时包含大写字母、小写字母与数字';
        FC.App.render(false);
        return false;
      }
      data.user.username = u;
      data.user.hasPassword = true;
      data.securityView.error = '';
      this.toast('密码已更新，旧设备令牌已吊销并写入审计日志');
      return true;
    },

    submitFullRecipe: function (fields) {
      const title = (fields.title || '').trim();
      if (title.length < 2 || title.length > 30) {
        data.publishView.error = '菜谱标题需为 2 至 30 字';
        FC.App.render(false);
        return false;
      }
      if (!(fields.steps || '').trim()) {
        data.publishView.error = '请填写分步做法说明';
        FC.App.render(false);
        return false;
      }
      data.myPosts.unshift({
        id: Date.now(),
        name: title,
        tag: fields.tag || '家常菜',
        servings: parseInt(fields.servings, 10) || 2,
        status: 'PENDING',
        statusLabel: '待审核',
        time: '20 分钟',
        submittedAt: '12-06',
        rejectReason: ''
      });
      data.publishView.title = '';
      data.publishView.error = '';
      data.publishView.tab = 'MINE';
      this.toast('已提交《' + title + '》至内容管理员审核队列');
      return true;
    }
  };

  FC.Store = Store;
})(window);
