/**
 * Photo upload to Cloudinary (free plan). The browser sends the image straight to Cloudinary with an
 * "unsigned" preset, so no secret is needed in the app. The Spring Boot API only stores the resulting https link.
 */
export const ACCEPTED_TYPES = ['image/png', 'image/jpeg', 'image/webp'];
export const MAX_FILE_MB = 10;
const MAX_SIDE = 1600;

const cloudName = () => import.meta.env.VITE_CLOUDINARY_CLOUD_NAME?.trim();
const preset = () => import.meta.env.VITE_CLOUDINARY_UPLOAD_PRESET?.trim();

export function isUploadConfigured(): boolean {
  return Boolean(cloudName() && preset());
}

/** A readable message when the file cannot be used, or null when it is fine. */
export function validateImage(file: Pick<File, 'type' | 'size' | 'name'>): string | null {
  if (!ACCEPTED_TYPES.includes(file.type)) return `${file.name}: only PNG, JPEG or WebP images are accepted.`;
  if (file.size > MAX_FILE_MB * 1024 * 1024) return `${file.name}: the image is larger than ${MAX_FILE_MB} MB.`;
  return null;
}

/** Shrinks big phone photos before upload (max 1600 px, JPEG). Falls back to the original if the browser cannot. */
async function shrink(file: File): Promise<Blob> {
  try {
    const bitmap = await createImageBitmap(file);
    const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height));
    if (scale === 1 && file.size < 1_500_000) return file;
    const canvas = document.createElement('canvas');
    canvas.width = Math.round(bitmap.width * scale);
    canvas.height = Math.round(bitmap.height * scale);
    canvas.getContext('2d')!.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
    const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.85));
    return blob ?? file;
  } catch {
    return file;
  }
}

/** Uploads one image and returns its https link. Throws an Error with a message safe to show. */
export async function uploadImage(file: File): Promise<string> {
  const problem = validateImage(file);
  if (problem) throw new Error(problem);
  if (!isUploadConfigured()) throw new Error('Photo upload is not set up yet. Paste an image link instead.');
  const body = new FormData();
  body.append('file', await shrink(file), file.name);
  body.append('upload_preset', preset()!);
  body.append('folder', 'boardinghouse-finder');
  let response: Response;
  try {
    response = await fetch(`https://api.cloudinary.com/v1_1/${cloudName()}/image/upload`, { method: 'POST', body });
  } catch {
    throw new Error(`${file.name}: could not reach the photo service. Check your internet connection.`);
  }
  const data = (await response.json().catch(() => ({}))) as { secure_url?: string; error?: { message?: string } };
  if (!response.ok || !data.secure_url) {
    throw new Error(`${file.name}: upload failed${data.error?.message ? ` (${data.error.message})` : ''}.`);
  }
  // Let Cloudinary pick the best format and a sensible size for web pages.
  return data.secure_url.replace('/upload/', '/upload/f_auto,q_auto,w_1280/');
}
