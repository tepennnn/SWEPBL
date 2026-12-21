# Hotel Reservation System, web UI

React pages (this folder) on top of a JSON API in `Waseda-SE/src/app/web`.

## Run the app (Java 11 or later, no Node needed)

1. Start the database: run `runServer.bat` in `dev_program_DB/mydb`. On a Mac, in that folder:
   `java -cp ../lib/hsqldb.jar org.hsqldb.Server -database mydb`
2. Run `app.web.WebServer` in Eclipse, from the `Waseda-SE` project.
3. Open http://localhost:8080

Demo accounts: `guest` / `guest123` (customer), `staff` / `staff123` (hotel staff).

## Run the tests

See `TEST_CASES.md` in the top folder.

## Change the pages (Node 22)

With the app running as above:

    npm install
    npm run dev

Open the address it prints. When you are done, `npm run build` writes the pages to
`Waseda-SE/webroot`, which the Java server serves. Commit that folder with your change.
