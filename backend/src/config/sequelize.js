/**
 * This file is part of the Sandy Andryanto Resto Application.
 *
 * @author     Sandy Andryanto <sandy.andryanto.official@gmail.com>
 * @copyright  2025
 *
 * For the full copyright and license information,
 * please view the LICENSE.md file that was distributed
 * with this source code.
 */

const { Sequelize } = require('sequelize');
const dbConfig = require('./db.config');

const options = {
    dialect: 'postgres',
    logging: false,
    define: {
        underscored: true,
        createdAt: 'created_at',
        updatedAt: 'updated_at'
    }
};

const sequelize = dbConfig.url
    ? new Sequelize(dbConfig.url, options)
    : new Sequelize(dbConfig.database, dbConfig.username, dbConfig.password, {
        ...options,
        host: dbConfig.host,
        port: dbConfig.port
    });

module.exports = sequelize;
