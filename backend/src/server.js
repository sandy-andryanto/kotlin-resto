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

const express = require('express');
const bodyParser = require('body-parser');
const cors = require("cors");
const jwt = require('./config/jwt.js');
const app = express();

const sequelize = require('./config/sequelize');
const dbSeed = require('./config/db.seed.js')
const PORT = process.env.APP_PORT || 8000;

app.use(bodyParser.urlencoded({ extended: true }))
app.use(bodyParser.json())
app.use(cors());
app.use(jwt());

require("./config/route.config")(app);

app.use(function (err, req, res, next) {
    if (err.status !== undefined && err.status != 200) {
        res.status(err.status).send({ error: err.message });
    } else if (!res.headersSent) {
        console.log(err);
        res.status(500).send({ error: 'Internal Server Error' });
    }
})

// Connect (tables come from `npm run db:migrate`), then start listening and seed initial data.
sequelize.authenticate()
    .then(() => {
        console.log("Database Connected Successfully!!");
        app.listen(PORT, () => {
            dbSeed.run().catch(err => console.log('Seeding failed', err))
            console.log(`${(new Date().toString())} - Server is listening on port ${PORT}`);
        });
    })
    .catch(err => {
        console.log('Could not connect to the database', err);
        process.exit(1);
    });