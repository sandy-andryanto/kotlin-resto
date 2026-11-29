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

const User = sequelize.define('User', {
    email: { type: DataTypes.STRING, allowNull: false, unique: true, validate: notEmpty },
    password: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    name: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    gender: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    phone: { type: DataTypes.STRING, allowNull: false, unique: true, validate: notEmpty },
    address: { type: DataTypes.TEXT, allowNull: false, validate: notEmpty },
    forgot_password_token: { type: DataTypes.STRING, allowNull: true },
    forgot_password_expired: { type: DataTypes.DATE, allowNull: true, defaultValue: DataTypes.NOW },
    status: { type: DataTypes.INTEGER, allowNull: false, defaultValue: 1 }
}, { tableName: 'users' });

module.exports = withLegacyId(User);
