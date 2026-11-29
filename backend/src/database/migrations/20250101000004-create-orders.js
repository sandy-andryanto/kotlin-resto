'use strict';

/** @type {import('sequelize-cli').Migration} */
module.exports = {
    async up(queryInterface, Sequelize) {
        await queryInterface.createTable('orders', {
            id: { type: Sequelize.INTEGER, primaryKey: true, autoIncrement: true, allowNull: false },
            order_number: { type: Sequelize.STRING, allowNull: false, unique: true },
            table_number: { type: Sequelize.STRING, allowNull: false, defaultValue: 'Take Away' },
            order_type: { type: Sequelize.STRING, allowNull: false },
            customer_name: { type: Sequelize.STRING, allowNull: false },
            cashier_name: { type: Sequelize.STRING, allowNull: false },
            total_item: { type: Sequelize.INTEGER, allowNull: false, defaultValue: 0 },
            total_paid: { type: Sequelize.DECIMAL(12, 2), allowNull: false, defaultValue: 0 },
            status: { type: Sequelize.INTEGER, allowNull: false, defaultValue: 0 },
            created_at: { type: Sequelize.DATE, allowNull: false, defaultValue: Sequelize.fn('NOW') },
            updated_at: { type: Sequelize.DATE, allowNull: false, defaultValue: Sequelize.fn('NOW') }
        });
        await queryInterface.addIndex('orders', ['status']);
        await queryInterface.addIndex('orders', ['table_number']);
    },

    async down(queryInterface) {
        await queryInterface.dropTable('orders');
    }
};
