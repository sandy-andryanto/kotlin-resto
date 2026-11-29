'use strict';

/** @type {import('sequelize-cli').Migration} */
module.exports = {
    async up(queryInterface, Sequelize) {
        await queryInterface.createTable('carts', {
            id: { type: Sequelize.INTEGER, primaryKey: true, autoIncrement: true, allowNull: false },
            order_number: { type: Sequelize.STRING, allowNull: false },
            menu_image: { type: Sequelize.STRING, allowNull: true },
            menu_name: { type: Sequelize.STRING, allowNull: false },
            qty: { type: Sequelize.INTEGER, allowNull: false, defaultValue: 0 },
            price: { type: Sequelize.DECIMAL(10, 2), allowNull: false, defaultValue: 0 },
            total: { type: Sequelize.DECIMAL(12, 2), allowNull: false, defaultValue: 0 },
            status: { type: Sequelize.INTEGER, allowNull: false, defaultValue: 1 },
            created_at: { type: Sequelize.DATE, allowNull: false, defaultValue: Sequelize.fn('NOW') },
            updated_at: { type: Sequelize.DATE, allowNull: false, defaultValue: Sequelize.fn('NOW') }
        });
        // carts.order_number points at orders.order_number (plain column, as in the Mongo version)
        await queryInterface.addIndex('carts', ['order_number']);
    },

    async down(queryInterface) {
        await queryInterface.dropTable('carts');
    }
};
