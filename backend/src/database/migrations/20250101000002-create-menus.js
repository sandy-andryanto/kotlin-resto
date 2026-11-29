'use strict';

/** @type {import('sequelize-cli').Migration} */
module.exports = {
    async up(queryInterface, Sequelize) {
        await queryInterface.createTable('menus', {
            id: { type: Sequelize.INTEGER, primaryKey: true, autoIncrement: true, allowNull: false },
            image: { type: Sequelize.STRING, allowNull: true },
            name: { type: Sequelize.STRING, allowNull: false, unique: true },
            category: { type: Sequelize.STRING, allowNull: false },
            description: { type: Sequelize.TEXT, allowNull: true },
            price: { type: Sequelize.DECIMAL(10, 2), allowNull: false, defaultValue: 0 },
            rating: { type: Sequelize.INTEGER, allowNull: false, defaultValue: 0 },
            status: { type: Sequelize.INTEGER, allowNull: false, defaultValue: 1 },
            created_at: { type: Sequelize.DATE, allowNull: false, defaultValue: Sequelize.fn('NOW') },
            updated_at: { type: Sequelize.DATE, allowNull: false, defaultValue: Sequelize.fn('NOW') }
        });
    },

    async down(queryInterface) {
        await queryInterface.dropTable('menus');
    }
};
