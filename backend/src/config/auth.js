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

const jwt = require('jsonwebtoken');
const User = require('../models/user.model');

async function authUser(req) {
    const bearerHeader = req.headers['authorization'];
    if (typeof bearerHeader === 'undefined') {
        return undefined
    }

    const bearerToken = bearerHeader.split(' ')[1];
    let authData;

    try {
        authData = jwt.verify(bearerToken, process.env.JWT_SECRET_KEY);
    } catch (err) {
        // invalid / expired token: treat as unauthenticated instead of crashing
        return undefined
    }

    const user_id = authData && authData["sub"]

    // Tokens issued before the MongoDB -> PostgreSQL migration carry an ObjectId
    // as `sub`; those are not valid ids anymore, so treat them as unauthenticated.
    if (user_id !== undefined && /^\d+$/.test(String(user_id))) {
        let user = await User.findByPk(Number(user_id), {
            attributes: { exclude: ['password', 'forgot_password_token', 'forgot_password_expired'] }
        })

        if (user !== undefined && user !== null) {
            return user.toJSON()
        }
    }

    return undefined
}

function errorHandler(err, req, res, next) {

    if (typeof (err) === 'string') {
        // custom application error
        return res.status(400).json({
            message: err
        });
    }

    if (err.name === 'UnauthorizedError') {
        // jwt authentication error
        return res.status(401).json({
            message: 'Invalid Token'
        });
    }

    // default to 500 server error
    return res.status(500).json({
        message: err.message
    });
}
 
module.exports =  { authUser, errorHandler }