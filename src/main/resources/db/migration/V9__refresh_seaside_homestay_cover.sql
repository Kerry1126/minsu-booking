-- Replace the sea-view homestay cover with a publicly reusable Unsplash photo.
UPDATE homestay
SET cover_image = '/images/yunhai-haifeng-keshe.jpg'
WHERE name = '云海·海风客舍';
