import * as XLSX from 'xlsx'

// Parse an uploaded .xlsx/.csv invoice sheet into normalized rows. The finance service does all
// data resolution (courses, terms, enrolled students) — this only reads the user's uploaded file.
// Tolerant of column order/casing.
export async function parseInvoiceRows(file) {
  const buf = await file.arrayBuffer()
  const wb = XLSX.read(buf, { type: 'array' })
  const ws = wb.Sheets[wb.SheetNames[0]]
  const json = XLSX.utils.sheet_to_json(ws, { defval: '' })
  return json.map((r, i) => {
    const get = (name) => {
      const key = Object.keys(r).find((k) => k.trim().toLowerCase() === name)
      return key != null ? r[key] : ''
    }
    return {
      row: i + 2, // sheet row number (header is row 1)
      course: String(get('course')).trim(),
      term: String(get('term')).trim(),
      amount: get('amount'),
    }
  })
}
