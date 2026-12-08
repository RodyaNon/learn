import "dotenv/config";
import { readdir, readFile } from "node:fs/promises";
import path from "node:path";
import { Client } from "pg";
import sharp from "sharp";

const photoRoot = process.env.PHOTO_ROOT;
const databaseUrl = process.env.DATABASE_URL;

if (!photoRoot) {
    throw new Error("缺少环境变量 PHOTO_ROOT");
}

if (!databaseUrl) {
    throw new Error("缺少环境变量 DATABASE_URL");
}

const entries = await readdir(photoRoot, {
    recursive: true,
    withFileTypes: true,
});

const files = entries.filter(
    (entry) =>
        entry.isFile() &&
        path.extname(entry.name).toLowerCase() === ".jpg",
);

console.log(`找到 ${files.length} 张 JPG 照片`);

const db = new Client({
    connectionString: databaseUrl,
});

let processed = 0;
let inserted = 0;
let updated = 0;

try {
    await db.connect();

    for (const entry of files) {
        const absolutePath = path.join(entry.parentPath, entry.name);

        const relativePath = path
            .relative(photoRoot, absolutePath)
            .split(path.sep)
            .join("/");

        const match = relativePath.match(
            /^(\d{4})\/(\d{4}-\d{2})\/(\d{4}-\d{2}-\d{2})\/(\d{4}-\d{2}-\d{2})-(\d+)\.jpg$/i,
        );

        if (!match) {
            throw new Error(`文件路径不符合命名规则：${relativePath}`);
        }

        const [, year, month, folderDate, fileDate, sequence] = match;

        if (
            year !== folderDate.slice(0, 4) ||
            month !== folderDate.slice(0, 7) ||
            fileDate !== folderDate
        ) {
            throw new Error(`目录与文件名中的日期不一致：${relativePath}`);
        }

        // 读取 JPG 二进制内容及尺寸；EXIF 旋转 90/270 度时需要交换宽高
        const imageData = await readFile(absolutePath);
        const {
            width: rawWidth,
            height: rawHeight,
            orientation,
        } = await sharp(imageData).metadata();

        if (!rawWidth || !rawHeight) {
            throw new Error(`无法读取图片尺寸：${relativePath}`);
        }

        const swapDimensions =
            orientation !== undefined && orientation >= 5 && orientation <= 8;
        const width = swapDimensions ? rawHeight : rawWidth;
        const height = swapDimensions ? rawWidth : rawHeight;

        const result = await db.query(
            `
                INSERT INTO non_photos (
                    photo_date,
                    sequence_no,
                    relative_path,
                    file_size,
                    width,
                    height,
                    image_data
                )
                VALUES ($1, $2, $3, $4, $5, $6, $7)
                ON CONFLICT (relative_path) DO UPDATE SET
                    file_size = EXCLUDED.file_size,
                    width = EXCLUDED.width,
                    height = EXCLUDED.height,
                    image_data = EXCLUDED.image_data
                RETURNING (xmax = 0) AS was_inserted
            `,
            [
                folderDate,
                Number(sequence),
                relativePath,
                imageData.length,
                width,
                height,
                imageData,
            ],
        );

        if (result.rows[0]?.was_inserted) {
            inserted++;
        } else {
            updated++;
        }

        processed++;

        if (processed % 100 === 0 || processed === files.length) {
            console.log(
                `已处理 ${processed}/${files.length}，新增 ${inserted}，更新 ${updated}`,
            );
        }
    }

    console.log("JPG 图片及元数据导入完成");
} finally {
    await db.end();
}
