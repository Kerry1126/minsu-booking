-- Pre-create a one-year daily inventory calendar for every available room.
-- Booking traffic therefore only performs atomic stock deduction and never
-- contends to create the first date-slot row.
INSERT IGNORE INTO room_inventory (room_id, inventory_date, stock, version)
SELECT r.id,
       DATE_ADD(CURDATE(), INTERVAL offsets.day_offset DAY),
       CASE WHEN EXISTS (
           SELECT 1 FROM orders o
           WHERE o.room_id = r.id
             AND o.status IN ('PENDING', 'PAID', 'CONFIRMED', 'COMPLETED')
             AND o.check_in_date <= DATE_ADD(CURDATE(), INTERVAL offsets.day_offset DAY)
             AND o.check_out_date > DATE_ADD(CURDATE(), INTERVAL offsets.day_offset DAY)
       ) THEN 0 ELSE 1 END,
       0
FROM room r
CROSS JOIN (
    SELECT ones.n + tens.n * 10 + hundreds.n * 100 AS day_offset
    FROM (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) ones
    CROSS JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
                UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) tens
    CROSS JOIN (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3) hundreds
) offsets
WHERE r.status = 1
  AND offsets.day_offset < 365;
