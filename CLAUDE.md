# Pull requests

- Open a pull request for every finished change, without asking.
- Merge your own pull request into `main` with a merge commit, without asking, once `gradle build` (Java 25, Gradle 9.4.1) passes on its last commit and it has no conflicts or open comments. Pull requests have no checks of their own, so run the build yourself.
- Every merge publishes a build that developer mode loads into running games. Check that the "Dev build" run on `main` succeeds.
- Ask before you merge something that could delete saved data or seems risky, and never merge a pull request of someone else without being asked.
