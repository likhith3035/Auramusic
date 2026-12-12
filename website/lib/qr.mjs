import QRCode from 'qrcode';

export async function generateQrSvg(text) {
  try {
    return await QRCode.toString(String(text || 'https://auramusic-kjov.onrender.com'), {
      type: 'svg',
      margin: 1,
      errorCorrectionLevel: 'M',
      color: {
        dark: '#07080b',
        light: '#f4f6fb',
      },
    });
  } catch {
    return '';
  }
}
