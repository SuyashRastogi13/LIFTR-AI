/** Save a Blob as a file: make a temporary link to it and click it. */
export function saveBlob(blob, fileName) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = fileName
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

/** File name for the month-so-far summary, e.g. liftr-ai-summary-2026-12-19.pdf */
export const summaryFileName = () => {
  const d = new Date()
  return `liftr-ai-summary-${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}.pdf`
}
