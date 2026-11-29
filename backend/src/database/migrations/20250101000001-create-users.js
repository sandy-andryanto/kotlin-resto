'use strict';

/** @type {import('sequelize-cli').Migration} */
module.exports = {
    async up(queryInterface, Sequelize) {
        await queryInterface.createTable('users', {
            id: { type: Sequelize.INTEGER, primaryKey: true, autoIncrement: true, allowNull: false },
            email: { type: Sequelize.STRING, allowNull: false, unique: true },
            password: { type: Sequelize.STRING, allowNull: false },
            name: { type: Sequelize.STRING, allowNull: false },
            gender: { type: Sequelize.STRING, allowNull: false },
            phone: { type: Sequelize.STRING, allowNull: false, unique: true },
            address: { type: Sequelize.TEXT, allowNull: false },
            forgot_password_token: { type: Sequelize.STRING, allowNull: true },
            forgot_password_expired: { type: Sequelize.DATE, allowNull: true },
            status: { type: Sequelize.INTEGER, allowNull: false, defaultValue: 1 },
            created_at: { type: Sequelize.DATE, allowNull: false, defaultValue: Sequelize.fn('NOW') },
            updated_at: { type: Sequelize.DATE, allowNull: false, defaultValue: Sequelize.fn('NOW') }
        });
    },

    async down(queryInterface) {
        await queryInterface.dropTable('users');
    }
};
