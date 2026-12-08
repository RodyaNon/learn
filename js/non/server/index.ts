import "dotenv/config";
import express from "express";
import { Pool } from "pg";

const app = express();
const pool = new Pool({
    connectionString: process.env.DATABASE_URL,
});

app.use(express.json());

const DAILY_PHOTO_LIMIT = 60;
// 每天固定随机抽取一部分照片
app.get("/api/photos", async (_req, res, next) => {
    try {
        const result = await pool.query(
            `
                SELECT id, relative_path, width, height, is_favorite, note
                FROM non_photos
                WHERE width IS NOT NULL AND height IS NOT NULL
                ORDER BY md5(
                                 id::text
                    || ':'
                    || to_char(
                        (now() AT TIME ZONE 'Asia/Shanghai')::date,
                        'YYYY-MM-DD'
                    )
                         )
                    LIMIT $1
            `,
            [DAILY_PHOTO_LIMIT],
        );

        const photos = result.rows.map((row) => ({
            id: Number(row.id),
            src: `/api/photos/${row.id}/image`,
            alt: row.relative_path,
            width: row.width,
            height: row.height,
            isFavorite: row.is_favorite,
            note: row.note ?? "",
        }));

        res.json(photos);
    } catch (error) {
        next(error);
    }
});

// 根据 ID 返回 JPG 图片
app.get("/api/photos/:id/image", async (req, res, next) => {
    try {
        const id = Number(req.params.id);

        if (!Number.isSafeInteger(id) || id <= 0) {
            res.sendStatus(400);
            return;
        }

        const result = await pool.query(
            "SELECT image_data FROM non_photos WHERE id = $1",
            [id],
        );

        if (result.rowCount === 0) {
            res.sendStatus(404);
            return;
        }

        res.type("image/jpeg");
        res.setHeader(
            "Cache-Control",
            "public, max-age=31536000, immutable",
        );
        res.send(result.rows[0].image_data);
    } catch (error) {
        next(error);
    }
});

// 收藏 / 取消收藏
app.patch("/api/photos/:id/favorite", async (req, res, next) => {
    try {
        const id = Number(req.params.id);
        const { isFavorite } = req.body ?? {};

        if (!Number.isSafeInteger(id) || id <= 0) {
            res.sendStatus(400);
            return;
        }

        if (typeof isFavorite !== "boolean") {
            res.status(400).json({ message: "isFavorite 必须是布尔值" });
            return;
        }

        const result = await pool.query(
            `
                UPDATE non_photos
                SET is_favorite = $1
                WHERE id = $2
                RETURNING is_favorite
            `,
            [isFavorite, id],
        );

        if (result.rowCount === 0) {
            res.sendStatus(404);
            return;
        }

        res.json({ id, isFavorite: result.rows[0].is_favorite });
    } catch (error) {
        next(error);
    }
});

// 保存笔记，空字符串统一存为 NULL
app.patch("/api/photos/:id/note", async (req, res, next) => {
    try {
        const id = Number(req.params.id);
        const { note } = req.body ?? {};

        if (!Number.isSafeInteger(id) || id <= 0) {
            res.sendStatus(400);
            return;
        }

        if (typeof note !== "string") {
            res.status(400).json({ message: "note 必须是字符串" });
            return;
        }

        const value = note.trim() === "" ? null : note;

        const result = await pool.query(
            `
                UPDATE non_photos
                SET note = $1
                WHERE id = $2
                RETURNING note
            `,
            [value, id],
        );

        if (result.rowCount === 0) {
            res.sendStatus(404);
            return;
        }

        res.json({ id, note: result.rows[0].note ?? "" });
    } catch (error) {
        next(error);
    }
});

// 删除照片：只删数据库记录，不碰磁盘文件
app.delete("/api/photos/:id", async (req, res, next) => {
    try {
        const id = Number(req.params.id);

        if (!Number.isSafeInteger(id) || id <= 0) {
            res.sendStatus(400);
            return;
        }

        const result = await pool.query(
            "DELETE FROM non_photos WHERE id = $1 RETURNING id",
            [id],
        );

        if (result.rowCount === 0) {
            res.sendStatus(404);
            return;
        }

        res.json({ id });
    } catch (error) {
        next(error);
    }
});

app.listen(3000, () => {
    console.log("API 服务已启动：http://localhost:3000");
});
