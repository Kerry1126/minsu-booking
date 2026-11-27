-- The review feature is not exposed in the current product, so remove its
-- unused persistence model and the derived review-count field.
DROP TABLE IF EXISTS review;

ALTER TABLE homestay
    DROP COLUMN review_count;
