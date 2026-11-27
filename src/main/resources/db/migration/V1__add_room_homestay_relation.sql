-- Run once against the existing minsu_booking database before deploying the backend changes.
-- This migration is additive: it preserves existing RoomType and Order data.

ALTER TABLE room
    ADD COLUMN homestay_id BIGINT NULL AFTER id;

-- Backfill rooms created under the legacy Homestay -> RoomType -> Room relation.
UPDATE room r
JOIN room_type rt ON rt.id = r.room_type_id
SET r.homestay_id = rt.homestay_id
WHERE r.homestay_id IS NULL;

ALTER TABLE room
    ADD INDEX idx_room_homestay_status (homestay_id, status),
    ADD INDEX idx_room_type_status (room_type_id, status),
    ADD UNIQUE KEY uk_room_homestay_number (homestay_id, room_number);

-- Do not remove room_type.homestay_id yet. The application reads it only as a
-- compatibility fallback for legacy rows during the transition.
