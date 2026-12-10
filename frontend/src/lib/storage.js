export const safeGet = (key) => {
  try { return localStorage.getItem(key) } catch { return null }
}
export const safeSet = (key, value) => {
  try { localStorage.setItem(key, value) } catch { /* storage unavailable */ }
}
export const safeRemove = (key) => {
  try { localStorage.removeItem(key) } catch { /* storage unavailable */ }
}
