package edu.bluemoon.apartments.data;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ResidentProfileDao {
    private final JdbcTemplate jdbcTemplate;

    public ResidentProfileDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<ResidentProfile> findForResident(long userId) {
        String sql = """
                SELECT id, user_id, secondary_email, secondary_phone,
                       emergency_contact_name, emergency_contact_phone,
                       preferred_contact_method
                FROM resident_profiles
                WHERE user_id = ?
                """;

        List<ResidentProfile> profiles = jdbcTemplate.query(
                sql,
                (resultSet, rowNumber) -> new ResidentProfile(
                        resultSet.getLong("id"),
                        resultSet.getLong("user_id"),
                        resultSet.getString("secondary_email"),
                        resultSet.getString("secondary_phone"),
                        resultSet.getString("emergency_contact_name"),
                        resultSet.getString("emergency_contact_phone"),
                        resultSet.getString("preferred_contact_method")),
                userId);

        return profiles.stream().findFirst();
    }

    public void createForResident(
            long residentId,
            String secondaryEmail,
            String secondaryPhone,
            String emergencyContactName,
            String emergencyContactPhone,
            String preferredContactMethod) {
        String sql = """
                INSERT INTO resident_profiles (
                    user_id, secondary_email, secondary_phone,
                    emergency_contact_name, emergency_contact_phone,
                    preferred_contact_method
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                residentId,
                secondaryEmail,
                secondaryPhone,
                emergencyContactName,
                emergencyContactPhone,
                preferredContactMethod);
    }
}