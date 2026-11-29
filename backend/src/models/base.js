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

/**
 * Keeps API responses shaped like the old Mongoose documents:
 * every row also exposes `_id` (same value as the new integer `id`).
 */
function withLegacyId(Model) {
    Model.prototype.toJSON = function () {
        const values = this.get({ plain: true });
        return { _id: values.id, ...values };
    };
    return Model;
}

// DECIMAL columns come back from pg as strings; expose them as numbers.
function decimalField(DataTypes, name, precision = 12, scale = 2) {
    return {
        type: DataTypes.DECIMAL(precision, scale),
        allowNull: false,
        defaultValue: 0,
        get() {
            const v = this.getDataValue(name);
            return v === null || v === undefined ? v : parseFloat(v);
        }
    };
}

const notEmpty = { notEmpty: true };

module.exports = { withLegacyId, decimalField, notEmpty };
