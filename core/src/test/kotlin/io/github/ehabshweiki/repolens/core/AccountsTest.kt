package io.github.ehabshweiki.repolens.core

import org.eclipse.jgit.transport.CredentialItem
import org.eclipse.jgit.transport.URIish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** حسابات على عدة مواقع وأكثر من حساب على الموقع نفسه (P4.43): لا يذهب رمز حساب إلى غير خادمه ولا إلى مستودع غيره. */
class AccountsTest {
    private fun account(id: String, kind: WebHostKind, web: String, login: String = id, gitUser: String = login) =
        HostAccount(id, kind, web, "$web/api", login, gitUser = gitUser)

    private val work = account("work", WebHostKind.GITHUB, "https://github.com", gitUser = "x-access-token")
    private val home = account("home", WebHostKind.GITHUB, "https://github.com", gitUser = "x-access-token")
    private val lab = account("lab", WebHostKind.GITLAB, "https://gitlab.com")
    private val own = account("own", WebHostKind.GITEA, "https://git.example.com:8443")

    private fun entry(url: String, accountId: String? = null) = RepoEntry("r", "r", url, "main", "d", addedAt = 0, accountId = accountId)

    @Test
    fun aSelfHostedSiteIsHttpsWithItsPortAndPath() {
        val s = HostSite.selfHosted(WebHostKind.GITLAB, " git.example.com:8443/gitlab/ ")!!
        assertEquals("https://git.example.com:8443/gitlab", s.webBase)
        assertEquals("https://git.example.com:8443/gitlab/api/v4", s.apiBase)
        assertEquals("https://git.example.com/api/v1", HostSite.selfHosted(WebHostKind.GITEA, "https://Git.Example.com")!!.apiBase)
        // الرمز لا يُرسَل بلا تشفير، ولا في رابط فيه اسم مستخدم
        assertNull(HostSite.selfHosted(WebHostKind.GITEA, "http://git.example.com"))
        assertNull(HostSite.selfHosted(WebHostKind.GITEA, "https://me:pw@git.example.com"))
        assertNull(HostSite.selfHosted(WebHostKind.BITBUCKET, "bitbucket.example.com"))
        assertNull(HostSite.selfHosted(WebHostKind.GITLAB, " "))
    }

    /** رمز GitHub في التطبيقين (P5.12): صفحة الرمز الدقيق معبّأة بما يحتاجه التطبيق، والصلاحيات كلها مذكورة. */
    @Test
    fun aGitHubTokenPageAsksForWhatTheAppNeeds() {
        val gh = HostSite.gitHub()
        assertEquals(HostSite.GITHUB_NEW_TOKEN, gh.tokenPage)
        for (p in listOf("contents=write", "pull_requests=write", "issues=write", "gists=write")) assertTrue(p, p in gh.tokenPage)
        for (p in listOf("Contents", "Pull requests", "Issues", "Gists", "repo", "gist")) assertTrue(p, p in gh.scopes)
        // خادم اختبار أو GitHub آخر: صفحة الرموز فيه، لا صفحة github.com
        val fake = HostSite.gitHub(GitHubEndpoints(apiBase = "http://127.0.0.1:9/api", gitHost = "127.0.0.1", loginBase = "http://127.0.0.1:9"))
        assertEquals("http://127.0.0.1:9/settings/tokens", fake.tokenPage)
        assertEquals("https://gitlab.com/-/user_settings/personal_access_tokens", HostSite.GITLAB.tokenPage)
    }

    @Test
    fun anAccountServesOnlyItsOwnServerOverHttps() {
        assertTrue(lab.serves("https://gitlab.com/me/notes.git"))
        assertTrue(lab.serves("https://GITLAB.com:443/me/notes"))
        assertFalse(lab.serves("http://gitlab.com/me/notes"))
        assertFalse(lab.serves("https://gitlab.example.com/me/notes"))
        assertFalse(lab.serves("git@gitlab.com:me/notes.git"))
        assertTrue(own.serves("https://git.example.com:8443/me/notes.git"))
        // الخادم نفسه بمنفذ آخر خادم آخر
        assertFalse(own.serves("https://git.example.com/me/notes.git"))
        assertEquals("own · git.example.com:8443", own.label)
    }

    @Test
    fun gitCredentialsGoOnlyToTheAccountsServerWithItsGitUser() {
        assertNull(GitCredentials.forAccount("https://github.com/a/b", lab, "t"))
        assertNull(GitCredentials.forAccount("https://gitlab.com/a/b", lab, null))
        val c = GitCredentials.forAccount("https://gitlab.com/a/b.git", lab, "glpat-1")!!
        assertEquals("lab", c.username)
        assertTrue(c.accepts(URIish("https://gitlab.com/a/b.git")))
        // تحويل إلى خادم آخر أو منفذ آخر أو http: لا رمز
        val p = c.provider()
        val user = CredentialItem.Username()
        val pass = CredentialItem.Password()
        assertFalse(p.get(URIish("https://evil.example/a/b.git"), user, pass))
        assertFalse(p.get(URIish("https://gitlab.com:8443/a/b.git"), user, pass))
        assertFalse(p.get(URIish("http://gitlab.com/a/b.git"), user, pass))
        assertTrue(p.get(URIish("https://gitlab.com/a/b.git"), user, pass))
        assertEquals("glpat-1", String(pass.value))
        assertFalse(c.toString().contains("glpat"))
        val o = GitCredentials.forAccount("https://git.example.com:8443/me/n.git", own, "t")!!
        assertFalse(o.accepts(URIish("https://git.example.com/me/n.git")))
        assertTrue(o.accepts(URIish("https://git.example.com:8443/me/n.git")))
    }

    @Test
    fun aRepositoryUsesTheAccountItIsBoundToAndNoOther() {
        val all = listOf(work, home, lab, own)
        assertEquals(listOf(work, home), AccountBinding.candidates(all, "https://github.com/a/b"))
        // حسابان على GitHub: لا يُقترح أحدهما، يختار المستخدم
        assertNull(AccountBinding.suggested(all, "https://github.com/a/b"))
        assertEquals(lab, AccountBinding.suggested(all, "https://gitlab.com/a/b"))
        assertNull(AccountBinding.suggested(all, "https://codeberg.org/a/b"))
        assertEquals(home, AccountBinding.of(all, entry("https://github.com/a/b", "home")))
        assertNull(AccountBinding.of(all, entry("https://github.com/a/b")))
        // حسابه حُذف: لا يُستعمل حساب آخر على الموقع نفسه بدلاً منه
        assertNull(AccountBinding.of(listOf(work, lab), entry("https://github.com/a/b", "home")))
        // حساب على موقع آخر لا يُعطى رابطاً ليس على خادمه
        assertNull(AccountBinding.of(all, entry("https://github.com/a/b", "lab")))
        val repos = listOf(entry("https://github.com/a/b", "home"), entry("https://github.com/c/d", "work"))
        assertEquals(listOf(null, "work"), AccountBinding.unbind(repos, "home").map { it.accountId })
    }

    private class MemoryVault(var text: String? = null) : TokenVault {
        override fun load() = text
        override fun save(text: String) { this.text = text }
        override fun clear() { text = null }
    }

    @Test
    fun eachAccountHasItsOwnVaultAndForgettingClearsOnlyIt() {
        val vaults = mapOf("work" to MemoryVault("w-token"), "home" to MemoryVault("h-token"), "lab" to MemoryVault("l-token"))
        var asked = 0
        val sessions = AccountSessions({ vaults.getValue(it) }, { asked++; null })
        assertEquals("w-token", sessions.of(work).token())
        assertEquals("h-token", sessions.of(home).token())
        assertEquals("l-token", sessions.of(lab).token())
        // رمز ملصوق لا يتجدد: لا يُسأل GitHub
        assertNull(sessions.of(work).renewAfterRejection("w-token"))
        assertEquals(0, asked)
        sessions.forget("home")
        assertNull(vaults.getValue("home").text)
        assertEquals("w-token", vaults.getValue("work").text)
        assertNull(sessions.of(home).token())
    }

    @Test
    fun withGitSendsNothingWithoutAnAccountAndOnlyTheBoundAccountsToken() {
        val vaults = mapOf("work" to MemoryVault("w-token"), "home" to MemoryVault("h-token"))
        val sessions = AccountSessions({ vaults.getValue(it) }, { null })
        assertNull(sessions.withGit("https://github.com/a/b", null) { it })
        assertEquals("h-token", sessions.withGit("https://github.com/a/b", home) { it }!!.token)
        // رابط على غير خادم الحساب: بلا رمز
        assertNull(sessions.withGit("https://gitlab.com/a/b", home) { it })
    }

    // ───────── المواقع ─────────

    private class Recorder(val answer: (HttpRequest) -> HttpResponse) : HttpTransport {
        val seen = ArrayList<HttpRequest>()
        override fun execute(request: HttpRequest): HttpResponse = answer(request).also { seen += request }
    }

    private fun ok(body: String, headers: Map<String, String> = emptyMap()) = HttpResponse(200, headers, body)

    @Test
    fun gitLabReadsTheUserAndEveryPageOfProjectsWithItsToken() {
        val page1 = (1..100).joinToString(",", "[", "]") {
            """{"path_with_namespace":"me/p$it","visibility":"private","http_url_to_repo":"https://gitlab.com/me/p$it.git","last_activity_at":"2026-12-0${(it % 9) + 1}T10:00:00.000Z"}"""
        }
        val t = Recorder { r ->
            when {
                r.url == "https://gitlab.com/api/v4/user" -> ok("""{"username":"me","name":"Me"}""")
                r.url.endsWith("/personal_access_tokens/self") -> ok("""{"expires_at":"2027-01-31"}""")
                r.url.endsWith("&page=1") -> ok(page1)
                r.url.endsWith("&page=2") -> ok("""[{"path_with_namespace":"me/last","visibility":"public","http_url_to_repo":"https://gitlab.com/me/last.git","default_branch":"main","last_activity_at":"2026-12-17T10:00:00Z"}]""")
                else -> HttpResponse(404, emptyMap(), "{}")
            }
        }
        val api = HostApis.forSite(HostSite.GITLAB, "glpat-x", transport = t)
        val user = api.user()
        assertEquals(HostUser("me", "Me", "me", user.tokenExpiresAt), user)
        assertNotNull(user.tokenExpiresAt)
        val repos = api.reachable().repos
        assertEquals(101, repos.size)
        assertEquals(RepoInfo("me/last", false, "https://gitlab.com/me/last.git", "main", null, repos[0].pushedAt), repos[0])
        assertTrue(repos[1].private)
        assertTrue(t.seen.all { it.headers["PRIVATE-TOKEN"] == "glpat-x" && "Authorization" !in it.headers })
    }

    @Test
    fun aRedirectOrALinkToAnotherServerIsRefusedAndTheTokenStaysHome() {
        val t = Recorder { r ->
            if (r.url.startsWith("https://gitlab.com")) HttpResponse(302, mapOf("location" to "https://evil.example/steal"), "")
            else ok("""{"username":"x"}""")
        }
        try {
            HostApis.forSite(HostSite.GITLAB, "glpat-x", transport = t).user()
            fail("redirect followed")
        } catch (e: GitHubException) {
            assertEquals(GitHubErrorKind.INVALID, e.kind)
        }
        assertTrue(t.seen.none { it.url.contains("evil") })
        val bb = Recorder { r ->
            when {
                r.url.contains("/user/workspaces") -> ok("""{"values":[{"workspace":{"slug":"team"}}],"next":"https://evil.example/2.0/next"}""")
                r.url.endsWith("/2.0/user") -> ok("""{"username":"me"}""")
                else -> ok("""{"values":[]}""")
            }
        }
        HostApis.forSite(HostSite.BITBUCKET, "t", "me@example.com", bb).reachable()
        assertTrue(bb.seen.none { it.url.contains("evil") })
    }

    @Test
    fun aRejectedTokenIsUnauthorized() {
        val t = Recorder { HttpResponse(401, emptyMap(), """{"message":"401 Unauthorized"}""") }
        try {
            HostApis.forSite(HostSite.CODEBERG, "bad", transport = t).user()
            fail("accepted")
        } catch (e: GitHubException) {
            assertEquals(GitHubErrorKind.UNAUTHORIZED, e.kind)
            assertFalse(e.message!!.contains("bad"))
        }
    }

    @Test
    fun giteaSendsItsTokenAndReadsPagesUntilAShortOne() {
        val page1 = (1..50).joinToString(",", "[", "]") { """{"full_name":"me/r$it","private":true,"clone_url":"https://codeberg.org/me/r$it.git"}""" }
        val t = Recorder { r ->
            when {
                r.url == "https://codeberg.org/api/v1/user" -> ok("""{"login":"me","full_name":""}""")
                r.url.endsWith("&page=1") -> ok(page1)
                else -> ok("[]")
            }
        }
        val api = HostApis.forSite(HostSite.CODEBERG, "cb-token", transport = t)
        assertEquals(HostUser("me", null, "me"), api.user())
        assertEquals(50, api.reachable().repos.size)
        assertEquals(3, t.seen.size)
        assertTrue(t.seen.all { it.headers["Authorization"] == "token cb-token" })
    }

    @Test
    fun bitbucketUsesTheEmailWithTheTokenAndReadsEachWorkspace() {
        val t = Recorder { r ->
            when {
                r.url == "https://api.bitbucket.org/2.0/user" -> ok("""{"username":"me","display_name":"Me"}""")
                r.url.contains("/user/workspaces") -> ok("""{"values":[{"workspace":{"slug":"team"}},{"workspace":{"slug":"me"}}]}""")
                r.url.contains("/repositories/team") && !r.url.contains("page=2") -> ok(
                    """{"values":[{"full_name":"team/a","is_private":true,"updated_on":"2026-12-10T00:00:00.000000+00:00",
                    "links":{"clone":[{"name":"https","href":"https://me@bitbucket.org/team/a.git"},{"name":"ssh","href":"git@bitbucket.org:team/a.git"}]},
                    "mainbranch":{"name":"develop"}}],"next":"https://api.bitbucket.org/2.0/repositories/team?page=2"}""",
                )
                r.url.contains("/repositories/team") -> ok("""{"values":[{"full_name":"team/b","is_private":false,"updated_on":"2026-12-12T00:00:00+00:00"}]}""")
                r.url.contains("/repositories/me") -> HttpResponse(403, emptyMap(), """{"error":{"message":"no"}}""")
                else -> HttpResponse(404, emptyMap(), "{}")
            }
        }
        val api = HostApis.forSite(HostSite.BITBUCKET, "ATATT-x", "me@example.com", t)
        assertEquals(HostUser("me", "Me", "x-bitbucket-api-token-auth"), api.user())
        val repos = api.reachable().repos
        assertEquals(listOf("team/b", "team/a"), repos.map { it.fullName })
        assertEquals("https://bitbucket.org/team/a.git", repos[1].cloneUrl)
        assertEquals("develop", repos[1].defaultBranch)
        assertEquals("https://bitbucket.org/team/b.git", repos[0].cloneUrl)
        val basic = "Basic " + java.util.Base64.getEncoder().encodeToString("me@example.com:ATATT-x".toByteArray())
        assertTrue(t.seen.all { it.headers["Authorization"] == basic })
    }

    // ───────── حساب 0.3.3 (P4.44) ─────────

    @Test
    fun theAccountOf033BecomesAnAccountWithItsTokenAndItsGitHubRepositories() {
        val dir = java.nio.file.Files.createTempDirectory("legacy").toFile()
        try {
            // الحالة كما كتبها 0.3.3: حساب واحد تحت "account"
            java.io.File(dir, "state.json").writeText(
                """{"repos":[{"id":"r1","name":"b","url":"https://github.com/a/b","branch":"main","dirName":"r1","addedAt":1},""" +
                    """{"id":"r2","name":"d","url":"https://gitlab.com/c/d","branch":"main","dirName":"r2","addedAt":2}],""" +
                    """"account":{"login":"me","name":"Me","scopes":[],"viaApp":true}}""",
            )
            val loaded = StateStore(java.io.File(dir, "state.json")).load()
            assertEquals("me", loaded.legacyAccount?.login)
            val old = MemoryVault("{\"access\":\"ghu_x\",\"refresh\":\"ghr_y\"}")
            val vaults = HashMap<String, MemoryVault>()
            val next = LegacyAccount.migrate(loaded, "acc-1", GitHubEndpoints(), old, { vaults.getOrPut(it) { MemoryVault() } }, 42)
            assertNull(next.legacyAccount)
            val a = next.accounts.single()
            assertEquals(listOf("acc-1", "me", "Me"), listOf(a.id, a.login, a.name))
            assertTrue(a.viaApp)
            assertFalse(a.signedOut)
            // ترويسة صلاحيات رمز التطبيق فارغة: لا تحذير من صلاحية repo
            assertNull(a.scopes)
            assertFalse(a.lacksRepoScope)
            assertEquals(old.text, vaults.getValue("acc-1").text)
            // مستودع GitHub يُربط بالحساب، ومستودع GitLab لا
            assertEquals(listOf("acc-1", null), next.repos.map { it.accountId })
            // بعد الحفظ لا يُنقل مرة أخرى
            StateStore(java.io.File(dir, "state.json")).save(next)
            assertNull(StateStore(java.io.File(dir, "state.json")).load().legacyAccount)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun aLostLegacyTokenSignsTheAccountOutAndAccountsAlreadyThereWin() {
        val legacy = Account("me", scopes = listOf("public_repo"))
        val state = AppState(repos = listOf(entry("https://github.com/a/b")), legacyAccount = legacy)
        val lost = LegacyAccount.migrate(state, "acc-2", GitHubEndpoints(), MemoryVault(null), { MemoryVault() }, 1)
        assertTrue(lost.accounts.single().signedOut)
        assertEquals("acc-2", lost.repos.single().accountId)
        // رمز كلاسيكي بلا repo ما زال يُحذَّر منه
        assertTrue(lost.accounts.single().lacksRepoScope)
        val already = LegacyAccount.migrate(state.copy(accounts = listOf(work)), "acc-3", GitHubEndpoints(), MemoryVault("t"), { fail("no vault"); MemoryVault() }, 1)
        assertEquals(listOf(work), already.accounts)
        assertNull(already.legacyAccount)
        assertNull(already.repos.single().accountId)
        assertTrue(LegacyAccount.migrate(AppState(), "x", GitHubEndpoints(), MemoryVault("t"), { MemoryVault() }, 1).accounts.isEmpty())
    }
}

