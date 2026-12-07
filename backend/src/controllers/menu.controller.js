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

const { Op } = require('sequelize')
const Menu = require('../models/menu.model')

// Case-insensitive "contains" match; escape LIKE wildcards typed by the user.
function contains(keyword) {
    return { [Op.iLike]: `%${String(keyword).replace(/[\\%_]/g, '\\$&')}%` }
}

async function list(req, res) {

    let page = Math.max(parseInt(req.query.page) || 1, 1);
    let limit = Math.min(Math.max(parseInt(req.query.limit) || 10, 1), 1000);
    let offset = ((page-1)*limit)
    let filter = {}

    if(req.query.search){
        let keyword = req.query.search
        filter = {
            [Op.or]: [
                { name: contains(keyword) },
                { category: contains(keyword) },
                { description: contains(keyword) }
            ]
        }
    }

    let menu = await Menu.findAll({ where: filter, limit: limit, offset: offset, order: [['rating', 'DESC'], ['id', 'ASC']] });
    res.status(200).send(menu);
    return;
}

module.exports = {
    list
}