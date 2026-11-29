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
const { withLegacyId, decimalField, notEmpty } = require('./base');

const Menu = sequelize.define('Menu', {
    image: { type: DataTypes.STRING, allowNull: true },
    name: { type: DataTypes.STRING, allowNull: false, unique: true, validate: notEmpty },
    category: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    description: { type: DataTypes.TEXT, allowNull: true },
    price: decimalField(DataTypes, 'price', 10, 2),
    rating: { type: DataTypes.INTEGER, allowNull: false, defaultValue: 0 },
    status: { type: DataTypes.INTEGER, allowNull: false, defaultValue: 1 }
}, { tableName: 'menus' });

module.exports = withLegacyId(Menu);
