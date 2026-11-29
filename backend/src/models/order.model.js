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

const Order = sequelize.define('Order', {
    order_number: { type: DataTypes.STRING, allowNull: false, unique: true, validate: notEmpty },
    table_number: { type: DataTypes.STRING, allowNull: false, defaultValue: 'Take Away', validate: notEmpty },
    order_type: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    customer_name: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    cashier_name: { type: DataTypes.STRING, allowNull: false, validate: notEmpty },
    total_item: { type: DataTypes.INTEGER, allowNull: false, defaultValue: 0 },
    total_paid: decimalField(DataTypes, 'total_paid', 12, 2),
    status: { type: DataTypes.INTEGER, allowNull: false, defaultValue: 0 }
}, {
    tableName: 'orders',
    indexes: [{ fields: ['status'] }, { fields: ['table_number'] }]
});

module.exports = withLegacyId(Order);
