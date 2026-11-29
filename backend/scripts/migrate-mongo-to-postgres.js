/**
 * One-off data migration: MongoDB (old Mongoose collections) -> PostgreSQL.
 *
 * Usage (run `npm run db:migrate` first, and run this BEFORE the first start of the new
 * server, otherwise the seeder fills the tables):
 *
 *   MONGO_URI="mongodb://localhost:27017/" MONGO_DB=yourdb npm run migrate:mongo
 *   npm run migrate:mongo -- --force      # wipe the PostgreSQL tables first
 *
 * MONGO_URI : your old DB_DSN value
 * MONGO_DB  : database name. If omitted, the name in the URI is used, else "test"
 *             (this is what Mongoose used when the DSN had no database name).
 *
 * The PostgreSQL side is read from the usual .env values (DB_HOST, DB_NAME, ... or DATABASE_URL).
 * Everything is copied in one transaction: if any row fails, nothing is written.
 *
 * Notes
 *  - Mongo ObjectIds are replaced by new integer ids (assigned in created_at order).
 *    Carts still link to orders through order_number, so relationships are kept.
 *  - created_at / updated_at are preserved.
 *  - Password hashes are copied as-is, so existing logins keep working.
 *  - Decimal128 values become NUMERIC.
 */

require('dotenv').config();

const sequelize = require('../src/config/sequelize');
const User = require('../src/models/user.model');
const Menu = require('../src/models/menu.model');
const Table = require('../src/models/table.model');
const Order = require('../src/models/order.model');
const Cart = require('../src/models/cart.model');

// ---- value helpers (Mongo types -> plain JS) -------------------------------------------------

function num(v, fallback = 0) {
    if (v === null || v === undefined) return fallback;
    if (typeof v === 'object' && '$numberDecimal' in v) v = v['$numberDecimal'];
    const n = parseFloat(v.toString());
    return Number.isFinite(n) ? n : fallback;
}

function int(v, fallback = 0) {
    return Math.trunc(num(v, fallback));
}

function date(v) {
    if (v === null || v === undefined) return null;
    const d = new Date(v);
    return Number.isNaN(d.getTime()) ? null : d;
}

function timestamps(doc) {
    const created = date(doc.created_at) || new Date();
    return { created_at: created, updated_at: date(doc.updated_at) || created };
}

// ---- per-collection mapping ------------------------------------------------------------------

const plan = [
    {
        collection: 'users', model: User,
        map: (d) => ({
            email: d.email, password: d.password, name: d.name, gender: d.gender,
            phone: d.phone, address: d.address,
            forgot_password_token: d.forgot_password_token || null,
            forgot_password_expired: date(d.forgot_password_expired),
            status: int(d.status, 1), ...timestamps(d)
        })
    },
    {
        collection: 'menus', model: Menu,
        map: (d) => ({
            image: d.image || null, name: d.name, category: d.category,
            description: d.description || null, price: num(d.price),
            rating: int(d.rating), status: int(d.status, 1), ...timestamps(d)
        })
    },
    {
        collection: 'tables', model: Table,
        map: (d) => ({
            name: d.name, description: d.description || null,
            status: int(d.status, 1), ...timestamps(d)
        })
    },
    {
        collection: 'orders', model: Order,
        map: (d) => ({
            order_number: d.order_number, table_number: d.table_number || 'Take Away',
            order_type: d.order_type, customer_name: d.customer_name, cashier_name: d.cashier_name,
            total_item: int(d.total_item), total_paid: num(d.total_paid),
            status: int(d.status), ...timestamps(d)
        })
    },
    {
        collection: 'carts', model: Cart,
        map: (d) => ({
            order_number: d.order_number, menu_image: d.menu_image || null, menu_name: d.menu_name,
            qty: int(d.qty), price: num(d.price), total: num(d.total),
            status: int(d.status, 1), ...timestamps(d)
        })
    }
];

// ---- migration -------------------------------------------------------------------------------

/**
 * @param {{ collection(name: string): { find(): { toArray(): Promise<object[]> } } }} source  a MongoDB Db
 * @param {{ force?: boolean, log?: Function }} options
 */
async function migrate(source, { force = false, log = console.log } = {}) {

    // The tables must already exist: run `npm run db:migrate` first.
    for (const { model } of plan) {
        try {
            await model.count();
        } catch (err) {
            throw new Error(`Table "${model.getTableName()}" is not available (${err.message}). Run "npm run db:migrate" first.`);
        }
    }

    if (force) {
        await sequelize.query('TRUNCATE users, menus, tables, orders, carts RESTART IDENTITY');
    } else {
        for (const { model } of plan) {
            if (await model.count() > 0) {
                throw new Error(`Table "${model.getTableName()}" already has rows. Re-run with --force to wipe PostgreSQL first.`);
            }
        }
    }

    const summary = {};
    const t = await sequelize.transaction();

    try {
        for (const { collection, model, map } of plan) {
            const docs = await source.collection(collection).find().toArray();

            // oldest first, so new integer ids follow the original creation order
            docs.sort((a, b) => (date(a.created_at) || 0) - (date(b.created_at) || 0));

            const rows = docs.map((doc, i) => {
                try {
                    return map(doc);
                } catch (err) {
                    throw new Error(`${collection}[${i}] (_id ${doc._id}): ${err.message}`);
                }
            });

            for (const row of rows) {
                try {
                    await model.create(row, { transaction: t, silent: true });
                } catch (err) {
                    const detail = (err.errors || []).map((e) => e.message).join('; ') || err.message;
                    throw new Error(`${collection}: could not insert ${JSON.stringify(row).slice(0, 160)} -> ${detail}`);
                }
            }

            summary[collection] = { mongo: docs.length };
            log(`${collection}: ${docs.length} row(s) copied`);
        }

        await t.commit();
    } catch (err) {
        await t.rollback();
        throw err;
    }

    // keep SERIAL sequences ahead of the copied rows
    for (const { model } of plan) {
        const table = model.getTableName();
        await sequelize.query(`SELECT setval(pg_get_serial_sequence('"${table}"', 'id'), COALESCE((SELECT MAX(id) FROM "${table}"), 1), (SELECT COUNT(*) > 0 FROM "${table}"))`);
    }

    for (const { collection, model } of plan) {
        summary[collection].postgres = await model.count();
        if (summary[collection].postgres !== summary[collection].mongo) {
            throw new Error(`Row count mismatch for ${collection}: ${JSON.stringify(summary[collection])}`);
        }
    }

    return summary;
}

async function main() {
    const { MongoClient } = require('mongodb');
    const uri = process.env.MONGO_URI;

    if (!uri) {
        console.error('Set MONGO_URI to your old MongoDB connection string (the old DB_DSN value).');
        process.exit(1);
    }

    const client = new MongoClient(uri);
    await client.connect();

    try {
        const db = client.db(process.env.MONGO_DB || undefined); // undefined -> name from the URI, else "test"
        console.log(`Reading from MongoDB database "${db.databaseName}"`);
        const summary = await migrate(db, { force: process.argv.includes('--force') });
        console.log('Done:', JSON.stringify(summary));
    } finally {
        await client.close();
        await sequelize.close();
    }
}

if (require.main === module) {
    main().catch((err) => {
        console.error('Migration failed:', err.message);
        process.exit(1);
    });
}

module.exports = { migrate };
