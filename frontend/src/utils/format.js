export const formatMoney = (value, currency) =>
  new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(Number(value))

export const monthLabel = (year, month) =>
  new Date(year, month - 1, 1).toLocaleDateString(undefined, { month: 'short', year: '2-digit' })
