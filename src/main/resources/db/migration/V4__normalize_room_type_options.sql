-- Normalize user-facing room options without changing room_type IDs, rooms,
-- or existing order relations.
UPDATE room_type
SET name = CASE
        WHEN max_guests >= 4 THEN '2B2B套房'
        WHEN name LIKE '%双床%' THEN '双床房'
        ELSE '大床房'
    END,
    bed_type = CASE
        WHEN max_guests >= 4 THEN '2室2卫'
        WHEN name LIKE '%双床%' THEN '双床'
        ELSE '大床'
    END,
    description = CASE
        WHEN max_guests >= 4 THEN '两室两卫套房，适合家庭或多人入住'
        WHEN name LIKE '%双床%' THEN '双床布局，适合好友结伴入住'
        ELSE '舒适大床房，适合双人入住'
    END
WHERE status = 1;
