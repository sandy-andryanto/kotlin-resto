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

const { DataTypes } = require('sequelize');
const sequelize = require('../config/sequelize');
const { withLegacyId, notEmpty } = require('./base');

const Table = sequelize.define('Table', {
    name: { type: DataTypes.STRING, allowNull: false, unique: true, validate: notEmpty },
    description: { type: DataTypes.TEXT, allowNull: true },
    status: { type: DataTypes.INTEGER, allowNull: false, defaultValue: 1 }
}, { tableName: 'tables' });

module.exports = withLegacyId(Table);
