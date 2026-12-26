package com.skillswap.post.service;

import com.skillswap.notification.entity.Notification.Type;
import com.skillswap.notification.service.NotificationService;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class CommunityService {
    private final JdbcClient db;
    private final NotificationService notices;

    public CommunityService(JdbcClient db, NotificationService notices) {
        this.db = db;
        this.notices = notices;
    }

    public static final List<String> LANGUAGES = List.of("English","Hindi","Marathi","Tamil","Telugu",
            "Bengali","Gujarati","Punjabi","Kannada","Malayalam","Odia","Urdu","Assamese");

    public String language(String name) {
        if (name == null) return "English";
        if (!LANGUAGES.contains(name)) throw new ResponseStatusException(BAD_REQUEST, "Unknown language");
        return name;
    }

    public record Feed(List<Map<String,Object>> posts, int page, boolean hasNext) {}

    // Fetch author, tag and viewer-specific activity together, without per-post API calls.
    private static final String VISIBLE = """
            WHERE NOT EXISTS (SELECT 1 FROM hidden_members WHERE viewer=:me AND member=p.author_id)
              AND NOT EXISTS (SELECT 1 FROM post_reports WHERE reporter=:me AND post_id=p.id)
            """;
    private static final String SELECT = """
            SELECT p.id, p.content, p.type, p.language, p.created_at AS "createdAt", p.updated_at AS "updatedAt",
                u.id AS "authorId", u.display_name AS "displayName", u.profile_image_url AS "profileImageUrl",
                s.id AS "skillId", s.name AS "skillName",
                (SELECT version FROM post_images WHERE post_id=p.id) AS "imageVersion",
                (SELECT count(*) FROM post_likes l WHERE post_id=p.id AND NOT EXISTS
                    (SELECT 1 FROM hidden_members WHERE viewer=:me AND member=l.member_id)) AS "likeCount",
                EXISTS (SELECT 1 FROM post_likes WHERE post_id=p.id AND member_id=:me) AS liked,
                (SELECT count(*) FROM post_comments c WHERE c.post_id=p.id AND NOT EXISTS
                    (SELECT 1 FROM hidden_members WHERE viewer=:me AND member=c.author_id)) AS "commentCount"
            FROM posts p JOIN users u ON p.author_id=u.id LEFT JOIN skills s ON p.skill_id=s.id
            """ + VISIBLE;

    public Feed feed(long me, Long author, String language, int page, int size) {
        var rows = db.sql(SELECT + """
                AND (:author=0 OR p.author_id=:author) AND (:lang='' OR p.language=:lang)
                ORDER BY p.created_at DESC, p.id DESC LIMIT :size OFFSET :start
                """).param("me",me).param("author",author == null ? 0L : author)
                .param("lang",language.isEmpty() ? "" : language(language))
                .param("size",size+1).param("start",page*size).query().listOfRows();
        return new Feed(rows.subList(0,Math.min(size,rows.size())),page,rows.size()>size);
    }

    public Map<String,Object> get(long me, long id) {
        var rows = db.sql(SELECT+" AND p.id=:id").param("me",me).param("id",id).query().listOfRows();
        if (rows.isEmpty()) throw new ResponseStatusException(NOT_FOUND);
        return rows.getFirst();
    }

    public List<Map<String,Object>> likers(long me, long id, long before) {
        author(me,id);
        return db.sql("""
                SELECT u.id, u.display_name AS "displayName", u.profile_image_url AS "profileImageUrl"
                FROM post_likes l JOIN users u ON u.id=l.member_id
                WHERE l.post_id=? AND u.id<? AND NOT EXISTS
                    (SELECT 1 FROM hidden_members WHERE viewer=? AND member=u.id)
                ORDER BY u.id DESC LIMIT 25
                """).params(id,before,me).query().listOfRows();
    }

    public byte[] image(long me, long id) {
        return db.sql("SELECT i.image FROM post_images i JOIN posts p ON p.id=i.post_id " + VISIBLE + " AND p.id=:id")
                .param("me",me).param("id",id)
                .query((rs,n) -> rs.getBytes(1)).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    public void saveImage(long id, byte[] image) {
        if (image == null) {
            db.sql("DELETE FROM post_images WHERE post_id=?").param(id).update();
        } else {
            db.sql("""
                    INSERT INTO post_images VALUES (?,?,?)
                    ON CONFLICT(post_id) DO UPDATE SET image=excluded.image, version=excluded.version
                    """).params(id,image,UUID.randomUUID().toString()).update();
        }
    }

    private long author(long me, long id) {
        return db.sql("SELECT p.author_id FROM posts p " + VISIBLE + " AND p.id=:id")
                .param("me",me).param("id",id).query(Long.class).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    public void like(long me, long id, boolean add) {
        long owner = author(me,id);
        if (add) {
            int added = db.sql("INSERT INTO post_likes VALUES (?,?) ON CONFLICT DO NOTHING").params(id,me).update();
            if (added == 1 && me != owner) notices.send(me,owner,Type.POST_LIKED,id);
        } else {
            db.sql("DELETE FROM post_likes WHERE post_id=? AND member_id=?").params(id,me).update();
            db.sql("DELETE FROM notifications WHERE type='POST_LIKED' AND request_id=? AND actor_id=?").params(id,me).update();
        }
    }

    public void comment(long me, long id, String body) {
        long owner = author(me,id);
        db.sql("INSERT INTO post_comments(post_id,author_id,body) VALUES (?,?,?)").params(id,me,body.strip()).update();
        if (me != owner) notices.send(me,owner,Type.POST_COMMENTED,id);
    }

    public List<Map<String,Object>> comments(long me, long id, long before) {
        author(me,id);
        return db.sql("""
                SELECT c.id,c.body,c.created_at AS "createdAt",u.id AS "authorId",u.display_name AS "displayName"
                FROM post_comments c JOIN users u ON u.id=c.author_id WHERE c.post_id=? AND c.id<?
                AND NOT EXISTS (SELECT 1 FROM hidden_members WHERE viewer=? AND member=c.author_id)
                ORDER BY c.id DESC LIMIT 20
                """).params(id,before,me).query().listOfRows();
    }

    public void removeComment(long me, long id) {
        if (db.sql("DELETE FROM post_comments WHERE id=? AND author_id=?").params(id,me).update()==0)
            throw new ResponseStatusException(NOT_FOUND);
    }

    public void report(long me, long id, String reason) {
        if (author(me,id)==me) throw new ResponseStatusException(BAD_REQUEST);
        db.sql("INSERT INTO post_reports(post_id,reporter,reason) VALUES (?,?,?) ON CONFLICT DO NOTHING")
                .params(id,me,reason.strip()).update();
    }

    public void clearNotices(long id) {
        db.sql("DELETE FROM notifications WHERE request_id=? AND type IN ('POST_LIKED','POST_COMMENTED')")
                .param(id).update();
    }

    public void block(long me, long target, boolean add) {
        if (target==me) throw new ResponseStatusException(BAD_REQUEST);
        if (!add) {
            db.sql("DELETE FROM blocked_users WHERE blocker=? AND blocked=?").params(me,target).update();
            return;
        }
        if (!db.sql("SELECT EXISTS(SELECT 1 FROM users WHERE id=?)").param(target).query(Boolean.class).single())
            throw new ResponseStatusException(NOT_FOUND);
        db.sql("INSERT INTO blocked_users VALUES (?,?) ON CONFLICT DO NOTHING").params(me,target).update();
        db.sql("""
                DELETE FROM notifications WHERE type IN ('POST_LIKED','POST_COMMENTED')
                AND ((actor_id=? AND recipient_id=?) OR (actor_id=? AND recipient_id=?))
                """).params(me,target,target,me).update();
    }

    public Map<String,Object> settings(long me) {
        return Map.of("languages",LANGUAGES,
                "selected",db.sql("SELECT language FROM user_languages WHERE user_id=? ORDER BY language")
                        .param(me).query(String.class).list(),
                "blocked",db.sql("""
                        SELECT id,display_name AS "displayName" FROM users JOIN blocked_users ON blocked=id
                        WHERE blocker=? ORDER BY display_name
                        """).param(me).query().listOfRows());
    }

    public void preferences(long me, Set<String> selected) {
        db.sql("DELETE FROM user_languages WHERE user_id=?").param(me).update();
        for (var name : selected)
            db.sql("INSERT INTO user_languages VALUES (?,?)").params(me,language(name)).update();
    }
}
