export type RecipeCard = {
  recipeId: number
  title: string
  coverUrl?: string
  tags?: string[]
  cookTimeMinutes: number
  source?: string
  featured?: boolean
}

export type ResultPage<T> = { list: T[]; total: number }

// 本地演示库使用对象键，正式图床返回的 HTTPS 地址直接使用。
const photos = ['broccoli_shrimp', 'milk_egg', 'tofu_soup', 'tomato_egg', 'ants_tree', 'spinach_salad', 'braised_pork']
export function picture(key = '') {
  if (key.startsWith('https://')) return key
  const file = key.split('/').pop() || ''
  return photos.some(name => file === name + '.jpg') ? '/assets/' + file : '/assets/login_hero.jpg'
}
