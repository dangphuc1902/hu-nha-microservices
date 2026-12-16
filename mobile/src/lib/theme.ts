export const colors = {
  bg: '#F6F7F9',
  surface: '#FFFFFF',
  text: '#1B1F24',
  muted: '#667085',
  border: '#E4E7EC',
  primary: '#1F7A5A',
  income: '#1F7A5A',
  expense: '#C2410C',
  error: '#B42318',
};

const vnd = new Intl.NumberFormat('vi-VN');
export const formatVnd = (n: number) => `${vnd.format(Math.round(n ?? 0))} ₫`;
