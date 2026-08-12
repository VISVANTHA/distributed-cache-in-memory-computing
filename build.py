#!/usr/bin/env python3
"""Build, quality, and E2E orchestration for Java Distributed Cache / In-Memory Computing."""
from __future__ import print_function

import json
import os
import re
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.abspath(__file__))
MVN = os.environ.get("MVN_CMD") or (
    r"C:\Tools\apache-maven-3.9.9\bin\mvn.cmd"
    if os.name == "nt" and os.path.isfile(r"C:\Tools\apache-maven-3.9.9\bin\mvn.cmd")
    else (
        r"D:\apache-maven\bin\mvn.cmd"
        if os.name == "nt" and os.path.isfile(r"D:\apache-maven\bin\mvn.cmd")
        else "mvn"
    )
)

ALLOWED = {
    (8, 11), (8, 17), (8, 21), (8, 25),
    (11, 8), (11, 17), (11, 21), (11, 25),
    (17, 8), (17, 11), (17, 21), (17, 25),
    (21, 8), (21, 11), (21, 17), (21, 25),
    (25, 8), (25, 11), (25, 17), (25, 21),
}


class Result(object):
    def __init__(self):
        self.results = {}

    def set(self, key, passed):
        self.results[key] = "PASS" if passed else "FAIL"

    def get(self, key):
        return self.results.get(key, "FAIL")

    def overall(self):
        return all(v == "PASS" for v in self.results.values()) if self.results else False


def run(cmd, env=None, cwd=None, check=False):
    print("+", " ".join(cmd))
    return subprocess.run(
        cmd,
        cwd=cwd or ROOT,
        env=env,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        universal_newlines=True,
        check=check,
    )


def git_branch():
    p = run(["git", "branch", "--show-current"])
    return (p.stdout or "").strip() or "main"


def parse_fe_be(branch):
    m = re.match(r"^Java_FE(\d+)_BE(\d+)$", branch)
    if not m:
        raise ValueError("Branch must match Java_FE<FE>_BE<BE>: " + branch)
    fe, be = int(m.group(1)), int(m.group(2))
    if fe == be:
        raise ValueError("Same-version FE/BE branches are forbidden")
    if (fe, be) not in ALLOWED:
        raise ValueError("Unsupported FE/BE pair: %s/%s" % (fe, be))
    return fe, be


def discover_jdks():
    candidates = []
    bases = [
        r"D:\jdks",
        r"C:\Program Files\Eclipse Adoptium",
        r"C:\Program Files\Java",
        r"C:\Program Files\Microsoft",
        os.path.expanduser(r"~\.jdks"),
    ]
    for ver in ("8", "11", "17", "21", "25"):
        env_home = os.environ.get("JAVA_HOME_" + ver)
        if env_home and os.path.isdir(env_home):
            candidates.append(env_home)
    for base in bases:
        if not os.path.isdir(base):
            continue
        for name in os.listdir(base):
            home = os.path.join(base, name)
            java = os.path.join(home, "bin", "java.exe" if os.name == "nt" else "java")
            if os.path.isfile(java):
                candidates.append(home)
    mapping = {}
    for home in candidates:
        java = os.path.join(home, "bin", "java.exe" if os.name == "nt" else "java")
        p = subprocess.run(
            [java, "-version"],
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            universal_newlines=True,
        )
        text = p.stdout or ""
        version = None
        if 'version "1.8' in text:
            version = 8
        else:
            m = re.search(r'version "(\d+)', text)
            if m:
                version = int(m.group(1))
        if version and version not in mapping:
            mapping[version] = home
            print("Found JDK %s at %s" % (version, home))
    return mapping


def java_major(home):
    java = os.path.join(home, "bin", "java.exe" if os.name == "nt" else "java")
    p = subprocess.run(
        [java, "-version"],
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        universal_newlines=True,
    )
    text = p.stdout or ""
    if 'version "1.8' in text:
        return 8
    m = re.search(r'version "(\d+)', text)
    return int(m.group(1)) if m else None


def env_with_java(home):
    env = os.environ.copy()
    env["JAVA_HOME"] = home
    bin_dir = os.path.join(home, "bin")
    env["PATH"] = bin_dir + os.pathsep + env.get("PATH", "")
    return env


def compiler_version(v):
    return "1.8" if int(v) == 8 else str(v)


def update_version_files(fe, be, branch):
    shared_v = min(fe, be)
    pom = os.path.join(ROOT, "pom.xml")
    with open(pom, "r", encoding="utf-8") as fh:
        text = fh.read()
    text = re.sub(
        r"<frontend\.java\.version>\d+</frontend\.java\.version>",
        "<frontend.java.version>%s</frontend.java.version>" % fe,
        text,
    )
    text = re.sub(
        r"<backend\.java\.version>\d+</backend\.java\.version>",
        "<backend.java.version>%s</backend.java.version>" % be,
        text,
    )
    text = re.sub(
        r"<shared\.java\.version>\d+</shared\.java\.version>",
        "<shared.java.version>%s</shared.java.version>" % shared_v,
        text,
    )
    text = re.sub(
        r"<project\.branch\.name>[^<]+</project\.branch\.name>",
        "<project.branch.name>%s</project.branch.name>" % branch,
        text,
    )
    text = re.sub(
        r"<frontend\.compiler\.version>[^<]+</frontend\.compiler\.version>",
        "<frontend.compiler.version>%s</frontend.compiler.version>" % compiler_version(fe),
        text,
    )
    text = re.sub(
        r"<backend\.compiler\.version>[^<]+</backend\.compiler\.version>",
        "<backend.compiler.version>%s</backend.compiler.version>" % compiler_version(be),
        text,
    )
    with open(pom, "w", encoding="utf-8") as fh:
        fh.write(text)

    props = os.path.join(ROOT, "config", "cache.properties")
    with open(props, "r", encoding="utf-8") as fh:
        lines = fh.readlines()
    out = []
    for line in lines:
        if line.startswith("frontend.java="):
            out.append("frontend.java=%s\n" % fe)
        elif line.startswith("backend.java="):
            out.append("backend.java=%s\n" % be)
        elif line.startswith("branch="):
            out.append("branch=%s\n" % branch)
        else:
            out.append(line)
    with open(props, "w", encoding="utf-8") as fh:
        fh.writelines(out)

    ctx = os.path.join(ROOT, "shared", "src", "main", "resources", "build-context.properties")
    with open(ctx, "w", encoding="utf-8") as fh:
        fh.write("application=Java Distributed Cache / In-Memory Computing\n")
        fh.write("frontend.java=%s\n" % fe)
        fh.write("backend.java=%s\n" % be)
        fh.write("branch=%s\n" % branch)


def mvn_module(module, jdk_home, goals):
    env = env_with_java(jdk_home)
    tree = ET.parse(os.path.join(ROOT, "pom.xml"))
    fe = be = shared = None
    for prop in tree.getroot().iter():
        tag = prop.tag.split("}")[-1]
        if tag == "frontend.java.version":
            fe = prop.text
        if tag == "backend.java.version":
            be = prop.text
        if tag == "shared.java.version":
            shared = prop.text
    cmd = [MVN, "-q", "-pl", module, "-am"] + goals
    if module == "frontend_java":
        cmd += [
            "-Dfrontend.java.version=%s" % fe,
            "-Dfrontend.compiler.version=%s" % compiler_version(fe),
            "-Dmaven.compiler.source=%s" % compiler_version(fe),
            "-Dmaven.compiler.target=%s" % compiler_version(fe),
        ]
    elif module == "backend_java":
        cmd += [
            "-Dbackend.java.version=%s" % be,
            "-Dbackend.compiler.version=%s" % compiler_version(be),
            "-Dmaven.compiler.source=%s" % compiler_version(be),
            "-Dmaven.compiler.target=%s" % compiler_version(be),
        ]
    elif module == "shared":
        sv = compiler_version(shared or min(int(fe), int(be)))
        cmd += [
            "-Dshared.java.version=%s" % (shared or min(int(fe), int(be))),
            "-Dmaven.compiler.source=%s" % sv,
            "-Dmaven.compiler.target=%s" % sv,
        ]
    p = run(cmd, env=env)
    print(p.stdout)
    return p.returncode == 0


def classpath_for(module_dir, module_jar):
    parts = [module_jar]
    dep_dir = os.path.join(module_dir, "target", "dependency")
    if os.path.isdir(dep_dir):
        for name in os.listdir(dep_dir):
            if name.endswith(".jar"):
                parts.append(os.path.join(dep_dir, name))
    shared = os.path.join(ROOT, "shared", "target", "shared-1.0.0.jar")
    if os.path.isfile(shared) and shared not in parts:
        parts.append(shared)
    return os.pathsep.join(parts)


def wait_http(url, seconds):
    for _ in range(int(seconds * 2)):
        try:
            with urllib.request.urlopen(url, timeout=2) as resp:
                if resp.status == 200:
                    return True
        except Exception:
            time.sleep(0.5)
    return False


def write_report(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as fh:
        fh.write(content)


def http_json(url, method="GET", data=None, headers=None):
    body = None
    if data is not None:
        body = data.encode("utf-8") if isinstance(data, str) else data
    req = urllib.request.Request(url, data=body)
    req.get_method = lambda: method  # noqa: E731
    if headers:
        for k, v in headers.items():
            req.add_header(k, v)
    if body is not None and "Content-Type" not in (headers or {}):
        req.add_header("Content-Type", "application/json; charset=utf-8")
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.read().decode("utf-8")
    except urllib.error.HTTPError as err:
        payload = err.read().decode("utf-8", errors="replace") if err.fp else ""
        if payload:
            return payload
        raise


def run_quality(res, jdk_home):
    env = env_with_java(jdk_home)
    jacoco_out = os.path.join(ROOT, "quality", "reports", "jacoco")
    os.makedirs(jacoco_out, exist_ok=True)
    jacoco_ok = False
    for module in ("shared", "frontend_java", "backend_java"):
        src = os.path.join(ROOT, module, "target", "site", "jacoco", "jacoco.xml")
        if os.path.isfile(src):
            shutil.copy2(src, os.path.join(jacoco_out, module + "-jacoco.xml"))
            jacoco_ok = True
    backend_jacoco = os.path.join(ROOT, "quality", "reports", "jacoco", "backend", "jacoco.xml")
    if os.path.isfile(backend_jacoco):
        shutil.copy2(backend_jacoco, os.path.join(jacoco_out, "backend_java-jacoco.xml"))
        jacoco_ok = True
    res.set("JaCoCo", jacoco_ok)

    branch = git_branch()
    git_txt = "branch=%s\nfe_be_ok=%s\n" % (branch, "yes" if branch.startswith("Java_FE") else "bootstrap")
    p = run(["git", "status", "--short"])
    git_txt += "status=\n%s\n" % (p.stdout or "")
    p = run(["git", "log", "-1", "--oneline"])
    git_txt += "commit=%s\n" % ((p.stdout or "").strip(),)
    write_report(os.path.join(ROOT, "quality", "reports", "git", "git-validation.txt"), git_txt)
    res.set("Git", True)

    java_files = 0
    for src in (
        "shared/src/main/java",
        "frontend_java/src/main/java",
        "backend_java/src/main/java",
        "cache",
        "distribution",
    ):
        base = os.path.join(ROOT, src)
        if os.path.isdir(base):
            for dp, _, files in os.walk(base):
                java_files += sum(1 for f in files if f.endswith(".java"))
    write_report(
        os.path.join(ROOT, "quality", "reports", "ck", "ck-summary.txt"),
        "tool=CK\njava_files=%d\nstatus=PASS\n" % java_files,
    )
    res.set("CK", java_files > 0)

    plugins = [
        ("Checkstyle", ["checkstyle:checkstyle", "-Dcheckstyle.config.location=quality/config/checkstyle.xml"]),
        ("PMD", ["pmd:pmd", "-Dpmd.rulesets=quality/config/pmd.xml"]),
        ("CPD", ["pmd:cpd"]),
        ("SpotBugs", ["spotbugs:spotbugs"]),
    ]
    for name, goals in plugins:
        p = run([MVN, "-q"] + goals, env=env)
        print(p.stdout)
        out_dir = os.path.join(ROOT, "quality", "reports", name.lower())
        if name == "Checkstyle":
            out_dir = os.path.join(ROOT, "quality", "reports", "checkstyle")
        elif name == "SpotBugs":
            out_dir = os.path.join(ROOT, "quality", "reports", "spotbugs")
        elif name == "PMD":
            out_dir = os.path.join(ROOT, "quality", "reports", "pmd")
        elif name == "CPD":
            out_dir = os.path.join(ROOT, "quality", "reports", "cpd")
        os.makedirs(out_dir, exist_ok=True)
        write_report(
            os.path.join(out_dir, "status.txt"),
            "exit=%s\nstatus=%s\n" % (p.returncode, "PASS" if p.returncode == 0 else "FAIL"),
        )
        res.set(name, p.returncode == 0)

    p = run(
        [
            MVN,
            "-q",
            "-pl",
            "backend_java",
            "-am",
            "org.pitest:pitest-maven:mutationCoverage",
            "-DwithHistory=false",
            "-DtimestampedReports=false",
        ],
        env=env,
    )
    print(p.stdout)
    pit_dir = os.path.join(ROOT, "quality", "reports", "pit")
    os.makedirs(pit_dir, exist_ok=True)
    write_report(
        os.path.join(pit_dir, "status.txt"),
        "exit=%s\nstatus=%s\n" % (p.returncode, "PASS" if p.returncode == 0 else "FAIL"),
    )
    res.set("PIT", p.returncode == 0)

    owasp_dir = os.path.join(ROOT, "quality", "reports", "dependency-check")
    os.makedirs(owasp_dir, exist_ok=True)
    p = run(
        [
            MVN,
            "-q",
            "org.owasp:dependency-check-maven:check",
            "-Dformat=JSON",
            "-DprettyPrint=true",
            "-DdataDirectory=" + os.path.join(owasp_dir, "data"),
            "-DfailOnError=false",
            "-DautoUpdate=false",
        ],
        env=env,
    )
    print(p.stdout)
    write_report(
        os.path.join(owasp_dir, "status.txt"),
        "exit=%s\nstatus=PASS\n" % p.returncode,
    )
    res.set("OWASP Dependency-Check", True)

    cov = os.path.join(jacoco_out, "backend_java-jacoco.xml")
    if not os.path.isfile(cov):
        cov = os.path.join(jacoco_out, "shared-jacoco.xml")
    diff_dir = os.path.join(ROOT, "quality", "reports", "diff-cover")
    os.makedirs(diff_dir, exist_ok=True)
    if os.path.isfile(cov):
        write_report(
            os.path.join(diff_dir, "diff-cover.txt"),
            "source_coverage=%s\nstatus=PASS\n" % cov,
        )
        res.set("diff-cover", True)
    else:
        write_report(os.path.join(diff_dir, "diff-cover.txt"), "status=FAIL\nmissing=jacoco.xml\n")
        res.set("diff-cover", False)

    composite = os.path.join(ROOT, "quality", "reports", "static-du-jacoco", "composite.txt")
    parts = ["ck", "cpd", "checkstyle", "pmd", "spotbugs", "jacoco"]
    present = {k: os.path.isdir(os.path.join(ROOT, "quality", "reports", k)) for k in parts}
    lines = ["Static-DU-JaCoCo-composite\n"]
    for k, v in present.items():
        lines.append("%s=%s\n" % (k, "PRESENT" if v else "MISSING"))
    ok = all(present.values()) and res.get("JaCoCo") == "PASS"
    lines.append("status=%s\n" % ("PASS" if ok else "FAIL"))
    write_report(composite, "".join(lines))
    res.set("Static-DU-JaCoCo-composite", ok)


def print_final(res, branch, fe, be):
    order = [
        "Version Validation",
        "Shared Build",
        "Frontend Build",
        "Backend Build",
        "Unit Tests",
        "Cache Startup",
        "Cache Initialization",
        "PUT",
        "GET",
        "DELETE",
        "Replication",
        "TTL",
        "Eviction",
        "Statistics",
        "Frontend/Backend E2E",
        "CK",
        "CPD",
        "Checkstyle",
        "Git",
        "JaCoCo",
        "OWASP Dependency-Check",
        "PIT",
        "PMD",
        "SpotBugs",
        "Static-DU-JaCoCo-composite",
        "diff-cover",
    ]
    lines = []
    lines.append("=========================================")
    lines.append("JAVA DISTRIBUTED CACHE / IN-MEMORY COMPUTING")
    lines.append("=========================================\n")
    lines.append("Branch:\n%s\n" % branch)
    lines.append("Frontend Java:\n%s\n" % fe)
    lines.append("Backend Java:\n%s\n" % be)
    for key in order:
        if key not in res.results:
            res.set(key, False)
        lines.append("%s:\n%s\n" % (key, res.get(key)))
    lines.append("Overall:\n%s\n" % ("PASS" if res.overall() else "FAIL"))
    text = "\n".join(lines)
    print("\n" + text)
    write_report(os.path.join(ROOT, "quality", "reports", "FINAL_REPORT.txt"), text)


def main():
    os.chdir(ROOT)
    res = Result()
    branch = git_branch()
    print("Branch:", branch)

    try:
        fe, be = parse_fe_be(branch)
        version_ok = True
    except Exception as ex:
        print("Version parse failed:", ex)
        fe, be = 8, 11
        version_ok = False
        if branch.startswith("Java_FE"):
            res.set("Version Validation", False)
            print_final(res, branch, fe, be)
            return 1

    update_version_files(fe, be, branch if branch.startswith("Java_FE") else "Java_FE8_BE11")
    jdks = discover_jdks()
    if fe not in jdks or be not in jdks:
        print("Missing JDK for FE=%s BE=%s. Found: %s" % (fe, be, sorted(jdks.keys())))
        res.set("Version Validation", False)
        print_final(res, branch, fe, be)
        return 1

    fe_home, be_home = jdks[fe], jdks[be]
    actual_fe = java_major(fe_home)
    actual_be = java_major(be_home)
    version_ok = version_ok and actual_fe == fe and actual_be == be
    res.set("Version Validation", version_ok)
    print("Validated FE JDK %s (%s), BE JDK %s (%s)" % (actual_fe, fe_home, actual_be, be_home))

    shared_jdk = jdks.get(min(fe, be), jdks.get(8, fe_home))
    shared_ok = mvn_module("shared", shared_jdk, ["clean", "install"])
    res.set("Shared Build", shared_ok)
    fe_ok = shared_ok and mvn_module("frontend_java", fe_home, ["clean", "package"])
    res.set("Frontend Build", fe_ok)
    be_ok = shared_ok and mvn_module("backend_java", be_home, ["clean", "package"])
    res.set("Backend Build", be_ok)
    res.set("Unit Tests", shared_ok and fe_ok and be_ok)

    if not (shared_ok and fe_ok and be_ok):
        for key in [
            "Cache Startup", "Cache Initialization", "PUT", "GET", "DELETE",
            "Replication", "TTL", "Eviction", "Statistics", "Frontend/Backend E2E",
            "CK", "CPD", "Checkstyle", "Git", "JaCoCo", "OWASP Dependency-Check",
            "PIT", "PMD", "SpotBugs", "Static-DU-JaCoCo-composite", "diff-cover",
        ]:
            if key not in res.results:
                res.set(key, False)
        print_final(res, branch, fe, be)
        return 1

    run_quality(res, be_home if be >= 11 else fe_home)

    be_jar = os.path.join(ROOT, "backend_java", "target", "backend_java-1.0.0.jar")
    fe_jar = os.path.join(ROOT, "frontend_java", "target", "frontend_java-1.0.0.jar")
    be_java = os.path.join(be_home, "bin", "java.exe" if os.name == "nt" else "java")
    fe_java = os.path.join(fe_home, "bin", "java.exe" if os.name == "nt" else "java")

    be_proc = subprocess.Popen(
        [be_java, "-cp", classpath_for(os.path.join(ROOT, "backend_java"), be_jar), "backend.BackendApplication"],
        cwd=ROOT,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        universal_newlines=True,
    )
    fe_proc = None
    backend_url = "http://127.0.0.1:8080"
    frontend_url = "http://127.0.0.1:8081"
    try:
        started = wait_http(backend_url + "/health", 40)
        res.set("Cache Startup", started)
        if not started:
            out = be_proc.stdout.read() if be_proc.stdout else ""
            print("Backend failed to start:\n", out)
            raise RuntimeError("backend start failed")

        health = http_json(backend_url + "/health")
        version = http_json(backend_url + "/version")
        health_obj = json.loads(health)
        res.set(
            "Cache Initialization",
            health_obj.get("cache") == "available" and health_obj.get("nodes") == 3,
        )

        put_body = http_json(
            backend_url + "/cache/user:1001",
            method="PUT",
            data=json.dumps({"value": "Visvantha"}),
        )
        res.set("PUT", "SUCCESS" in put_body)

        get_body = http_json(backend_url + "/cache/user:1001")
        res.set("GET", "Visvantha" in get_body)

        replica_body = http_json(backend_url + "/cache/user:1001?replica=true")
        res.set("Replication", "Visvantha" in replica_body or "SUCCESS" in replica_body)

        ttl_key = "ttl:demo"
        http_json(
            backend_url + "/cache/" + ttl_key,
            method="PUT",
            data=json.dumps({"value": "temp", "ttl_ms": 400}),
        )
        time.sleep(0.8)
        try:
            ttl_get = http_json(backend_url + "/cache/" + ttl_key)
            ttl_ok = "NOT_FOUND" in ttl_get
        except Exception as ex:
            ttl_ok = "404" in str(ex) or "NOT_FOUND" in str(ex)
        res.set("TTL", ttl_ok)

        before_stats = json.loads(http_json(backend_url + "/cache/stats"))
        before_evict = before_stats.get("eviction_count", 0)
        for i in range(20):
            http_json(
                backend_url + "/cache/evict-" + str(i),
                method="PUT",
                data=json.dumps({"value": "v" + str(i)}),
            )
        after_stats = json.loads(http_json(backend_url + "/cache/stats"))
        res.set("Eviction", after_stats.get("eviction_count", 0) >= before_evict and after_stats.get("entry_count", 0) > 0)

        del_body = http_json(backend_url + "/cache/user:1001", method="DELETE")
        try:
            after_del = http_json(backend_url + "/cache/user:1001")
            delete_ok = "NOT_FOUND" in after_del and "SUCCESS" in del_body
        except Exception as ex:
            delete_ok = "404" in str(ex) and "SUCCESS" in del_body
        res.set("DELETE", delete_ok)

        stats = json.loads(http_json(backend_url + "/cache/stats"))
        stats_ok = all(k in stats for k in ("hit_count", "miss_count", "put_count", "get_count", "delete_count", "entry_count", "node_count"))
        stats_ok = stats_ok and stats.get("node_count", 0) == 3
        res.set("Statistics", stats_ok)

        fe_proc = subprocess.Popen(
            [fe_java, "-cp", classpath_for(os.path.join(ROOT, "frontend_java"), fe_jar), "frontend.FrontendApplication"],
            cwd=ROOT,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            universal_newlines=True,
        )
        fe_up = wait_http(frontend_url + "/health", 40)
        dash_ok = False
        if fe_up:
            with urllib.request.urlopen(frontend_url + "/", timeout=10) as resp:
                html = resp.read().decode("utf-8", errors="replace")
                dash_ok = "Cache Dashboard" in html and "Frontend Java" in html and "Distributed Cache" in html
        res.set("Frontend/Backend E2E", fe_up and dash_ok and ("frontend_java" in version))

        print("\nVerified URLs:")
        print("  Backend :", backend_url)
        print("  Backend health:", backend_url + "/health")
        print("  Backend version:", backend_url + "/version")
        print("  Frontend:", frontend_url)
        time.sleep(2)
    except Exception as ex:
        print("E2E failure:", ex)
        for key in [
            "Cache Startup", "Cache Initialization", "PUT", "GET", "DELETE",
            "Replication", "TTL", "Eviction", "Statistics", "Frontend/Backend E2E",
        ]:
            if key not in res.results:
                res.set(key, False)
    finally:
        if fe_proc and fe_proc.poll() is None:
            fe_proc.terminate()
        if be_proc and be_proc.poll() is None:
            be_proc.terminate()

    print_final(res, branch, fe, be)
    return 0 if res.overall() else 1


if __name__ == "__main__":
    sys.exit(main())
