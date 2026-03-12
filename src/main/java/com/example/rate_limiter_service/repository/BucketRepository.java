package com.example.rate_limiter_service.repository;

import com.example.rate_limiter_service.model.Bucket;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class BucketRepository {

    private final JdbcTemplate jdbcTemplate;

    public BucketRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Bucket> findByBucketKeyForUpdate(String bucketKey) {
        String sql = """
                SELECT bucket_key, tokens, last_refill_at
                FROM rl_bucket
                WHERE bucket_key = ?
                FOR UPDATE
                """;

        List<Bucket> buckets = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Bucket(
                        rs.getString("bucket_key"),
                        rs.getBigDecimal("tokens"),
                        rs.getObject("last_refill_at", OffsetDateTime.class)
                ),
                bucketKey
        );

        return buckets.stream().findFirst();
    }

    public void insert(String bucketKey, BigDecimal tokens, OffsetDateTime lastRefillAt) {
        String sql = """
                INSERT INTO rl_bucket (bucket_key, tokens, last_refill_at)
                VALUES (?, ?, ?)
                """;

        jdbcTemplate.update(sql, bucketKey, tokens, lastRefillAt);
    }

    public void update(String bucketKey, BigDecimal tokens, OffsetDateTime lastRefillAt) {
        String sql = """
                UPDATE rl_bucket
                SET tokens = ?, last_refill_at = ?
                WHERE bucket_key = ?
                """;

        jdbcTemplate.update(sql, tokens, lastRefillAt, bucketKey);
    }
}