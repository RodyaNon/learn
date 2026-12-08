import { Client } from "pg";
import "dotenv/config";

const adminUrl = process.env.ADMIN_DATABASE_URL;
const databaseName = "non";

if (!adminUrl) {
    throw new Error("缺少环境变量 ADMIN_DATABASE_URL");
}

if (!/^[a-z_][a-z0-9_]*$/.test(databaseName)) {
    throw new Error("数据库名称只能包含小写字母、数字和下划线");
}

// 连接 PostgreSQL 默认维护数据库，用于创建 non 数据库
const admin = new Client({
    connectionString: adminUrl,
});

try {
    await admin.connect();

    const result = await admin.query(
        "SELECT 1 FROM pg_database WHERE datname = $1",
        [databaseName],
    );

    if (result.rowCount === 0) {
        // PostgreSQL 标识符不能使用查询参数，因此前面已校验数据库名
        await admin.query(`CREATE DATABASE "${databaseName}"`);
        console.log(`数据库已创建：${databaseName}`);
    } else {
        console.log(`数据库已存在：${databaseName}`);
    }
} finally {
    await admin.end();
}

// 将连接地址中的维护数据库替换为 non
const databaseUrl = new URL(adminUrl);
databaseUrl.pathname = `/${databaseName}`;

const db = new Client({
    connectionString: databaseUrl.toString(),
});

try {
    await db.connect();

    await db.query(`
        CREATE TABLE IF NOT EXISTS non_photos (
            id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

            photo_date DATE NOT NULL,

            sequence_no INTEGER NOT NULL
                CHECK (sequence_no > 0),

            relative_path TEXT NOT NULL UNIQUE,
            file_size BIGINT,
            width INTEGER,
            height INTEGER,

            is_favorite BOOLEAN NOT NULL DEFAULT FALSE,
            note TEXT,
            image_data BYTEA NOT NULL,

            UNIQUE (photo_date, sequence_no)
        );

        CREATE INDEX IF NOT EXISTS idx_non_photos_date
            ON non_photos (photo_date DESC, sequence_no ASC);
    `);

    console.log(`数据表初始化完成：${databaseName}.non_photos`);
} finally {
    await db.end();
}
