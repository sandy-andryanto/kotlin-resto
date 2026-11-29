/**
 * Connection settings for sequelize-cli (npm run db:migrate ...).
 * Uses the same .env values as the application.
 */
const dbConfig = require('./db.config');

const base = dbConfig.url
    ? { url: dbConfig.url }
    : {
        host: dbConfig.host,
        port: dbConfig.port,
        database: dbConfig.database,
        username: dbConfig.username,
        password: dbConfig.password
    };

const config = { ...base, dialect: 'postgres', logging: false };

module.exports = {
    development: config,
    test: config,
    production: config
};
