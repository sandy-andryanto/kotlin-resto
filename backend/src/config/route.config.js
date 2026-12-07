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

const router = require('express').Router();

// Express 4 does not catch rejected promises from async handlers; forward them to the error handler.
const wrap = (fn) => (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);
const auth = require("../controllers/auth.controller.js");
const history = require("../controllers/history.controller.js");
const home = require("../controllers/home.controller.js");
const menu = require("../controllers/menu.controller.js");
const order = require("../controllers/order.controller.js");
const profile = require("../controllers/profile.controller.js");

// Check Connection
router.get("/ping", function (req, res) {
    res.status(200).send({ message: "Connected Established !!" });
    return;
});

// Auth Section
router.post('/auth/login', wrap(auth.login));
router.post('/auth/email/forgot', wrap(auth.forgot));
router.post('/auth/email/reset/:token', wrap(auth.reset));

// History Section
router.get('/history/list', wrap(history.list));
router.get('/history/detail/:id', wrap(history.detail));

// Home Section
router.get('/home/summary', wrap(home.summary));
router.get('/home/table', wrap(home.table));

// Menu Section
router.get('/menu/list', wrap(menu.list));

// Order Section
router.get('/order/pending', wrap(order.pending));
router.get('/order/items', wrap(order.items));
router.get('/order/initial', wrap(order.initial));
router.post('/order/save', wrap(order.save));
router.get('/order/detail/:id', wrap(order.detail));
router.get('/order/dinein/:id', wrap(order.dineIn));

// Profile Section
router.get('/profile/detail', wrap(profile.detail));
router.post('/profile/update', wrap(profile.update));
router.post('/profile/password', wrap(profile.password));

module.exports = app => {
    app.use('/api', [router]);
};