package com.psr.service;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AnnouncementService {
    private final JdbcTemplate jdbc;
    private final PhotoStorageService photos;

    public AnnouncementService(JdbcTemplate jdbc,
            @Value("${psr.announcements.storage-dir:${user.home}/.local/share/public-service-reporting-system/announcements}") String directory) {
        this.jdbc = jdbc;
        this.photos = new PhotoStorageService(directory);
    }

    public record Photo(long id, String credit, String sourceUrl, String licenseName) { }
    public record Entry(long id, long authorityId, String authorityName, String category, String title,
                        String body, boolean published, List<Photo> photos) { }
    public record Page(List<Entry> content, boolean hasMore) { }

    public Page list(int page, boolean admin) {
        if (page < 0 || page > 1000000) throw new IllegalArgumentException("Invalid page.");
        String sql = "SELECT n.id, n.authority_id, a.name, a.service_category, n.title, n.body, n.published "
            + "FROM announcement n JOIN authority a ON a.id = n.authority_id "
            + (admin ? "" : "WHERE n.published = TRUE ") + "ORDER BY n.id DESC LIMIT 21 OFFSET ?";
        List<Entry> entries = jdbc.query(sql, (rs, row) -> new Entry(rs.getLong(1), rs.getLong(2), rs.getString(3),
            rs.getString(4), rs.getString(5), rs.getString(6), rs.getBoolean(7), List.of()), (long) page * 20);
        boolean more = entries.size() > 20;
        List<Entry> result = new ArrayList<>();
        for (Entry entry : entries.subList(0, Math.min(20, entries.size()))) {
            List<Photo> images = jdbc.query("SELECT id, credit, source_url, license_name FROM announcement_photo WHERE announcement_id = ? ORDER BY id",
                (rs, row) -> new Photo(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)), entry.id());
            result.add(new Entry(entry.id(), entry.authorityId(), entry.authorityName(), entry.category(),
                entry.title(), entry.body(), entry.published(), images));
        }
        return new Page(result, more);
    }

    @Transactional
    public long create(long authorityId, String title, String body, String credit, String sourceUrl,
                       String license, MultipartFile[] files) {
        title = required(title, 160, "title");
        body = required(body, 2000, "announcement text");
        Credit attribution = validatePhotos(credit, sourceUrl, license, files);
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM authority WHERE id = ?", Integer.class, authorityId);
        if (count == null || count != 1) throw new IllegalArgumentException("Choose an existing service desk.");

        var keys = new GeneratedKeyHolder();
        String finalTitle = title, finalBody = body;
        jdbc.update(connection -> {
            var statement = connection.prepareStatement("INSERT INTO announcement (authority_id, title, body) VALUES (?, ?, ?)", new String[]{"id"});
            statement.setLong(1, authorityId);
            statement.setString(2, finalTitle);
            statement.setString(3, finalBody);
            return statement;
        }, keys);
        long id = keys.getKey().longValue();
        storePhotos(id, attribution, files);
        return id;
    }

    @Transactional
    public void addPhotos(long id, String credit, String sourceUrl, String license, MultipartFile[] files) {
        Credit attribution = validatePhotos(credit, sourceUrl, license, files);
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM announcement WHERE id = ?", Integer.class, id);
        if (count == null || count != 1) throw new IllegalArgumentException("Announcement not found.");
        storePhotos(id, attribution, files);
    }

    private record Credit(String name, String source, String license) { }

    private Credit validatePhotos(String credit, String sourceUrl, String license, MultipartFile[] files) {
        credit = required(credit, 255, "photo credit");
        license = required(license, 100, "photo license");
        sourceUrl = sourceUrl == null || sourceUrl.isBlank() ? null : sourceUrl.trim();
        if (sourceUrl != null) {
            try {
                URI uri = URI.create(sourceUrl);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null || sourceUrl.length() > 1000)
                    throw new IllegalArgumentException();
            } catch (IllegalArgumentException exception) { throw new IllegalArgumentException("Use a valid HTTPS source link."); }
        }
        if (files == null || files.length == 0 || files.length > 10) throw new IllegalArgumentException("Choose 1 to 10 photos per upload.");
        return new Credit(credit, sourceUrl, license);
    }

    private void storePhotos(long id, Credit credit, MultipartFile[] files) {
        // Files live outside the database. Remove them if the transaction fails.
        List<String> stored = new ArrayList<>();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) stored.forEach(photos::delete);
            }
        });
        for (MultipartFile file : files) {
            var saved = photos.save(file);
            stored.add(saved.storageKey());
            jdbc.update("INSERT INTO announcement_photo (announcement_id, storage_key, content_type, credit, source_url, license_name) VALUES (?, ?, ?, ?, ?, ?)",
                id, saved.storageKey(), saved.contentType(), credit.name(), credit.source(), credit.license());
        }
    }

    @Transactional
    public void updateDetails(long id, String title, String body) {
        title = required(title, 160, "title");
        body = required(body, 2000, "announcement text");
        int changed = jdbc.update("UPDATE announcement SET title = ?, body = ? WHERE id = ?", title, body, id);
        if (changed == 0) throw new IllegalArgumentException("Announcement not found.");
    }

    @Transactional
    public void setPublished(long id, boolean published) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM announcement WHERE id = ?", Integer.class, id);
        if (count == null || count == 0) throw new IllegalArgumentException("Announcement not found.");
        jdbc.update("UPDATE announcement SET published = ? WHERE id = ?", published, id);
    }

    public PhotoStorageService.PhotoContent readPhoto(long id) {
        List<String> keys = jdbc.query("SELECT p.storage_key FROM announcement_photo p JOIN announcement n ON n.id = p.announcement_id WHERE p.id = ? AND n.published = TRUE",
            (rs, row) -> rs.getString(1), id);
        if (keys.isEmpty()) throw new PhotoStorageService.PhotoException(org.springframework.http.HttpStatus.NOT_FOUND, "Photo not found.");
        return photos.read(keys.get(0));
    }

    private String required(String value, int max, String label) {
        if (value == null || value.isBlank() || value.trim().length() > max) throw new IllegalArgumentException("Provide a valid " + label + ".");
        return value.trim();
    }
}
