#define _GNU_SOURCE
#undef _FORTIFY_SOURCE
#include <dlfcn.h>
#include <errno.h>
#include <fcntl.h>
#include <stdarg.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

static const char *rewrite_path(const char *path, char *buf, size_t sz) {
    if (!path) return NULL;
    const char *home = getenv("HOME");
    const char *tmp = getenv("TMPDIR");
    if (home && strncmp(path, "/data/data/com.termux/files/home", 32) == 0) {
        snprintf(buf, sz, "%s%s", home, path + 32);
        return buf;
    }
    if (tmp && strncmp(path, "/data/data/com.termux/files/usr/tmp", 35) == 0) {
        snprintf(buf, sz, "%s%s", tmp, path + 35);
        return buf;
    }
    if (tmp && strncmp(path, "/tmp", 4) == 0 && (path[4] == '/' || path[4] == '\0')) {
        snprintf(buf, sz, "%s%s", tmp, path + 4);
        return buf;
    }
    return path;
}

int open(const char *pathname, int flags, ...) {
    static int (*real_open)(const char *, int, ...) = NULL;
    if (!real_open) real_open = dlsym(RTLD_NEXT, "open");
    if (pathname && strcmp(pathname, "/dev/tty") == 0) return dup(0);

    char buf[1024];
    const char *p = rewrite_path(pathname, buf, sizeof(buf));
    mode_t mode = 0;
    if (flags & O_CREAT) {
        va_list ap;
        va_start(ap, flags);
        mode = (mode_t)va_arg(ap, int);
        va_end(ap);
    }
    int fd = real_open(p, flags, mode);
    if (fd < 0 && errno == EACCES) {
        dprintf(2, "[EACCES] open: %s\n", p ? p : "(null)");
        errno = EACCES;
    }
    return fd;
}

int openat(int dirfd, const char *pathname, int flags, ...) {
    static int (*real_openat)(int, const char *, int, ...) = NULL;
    if (!real_openat) real_openat = dlsym(RTLD_NEXT, "openat");
    if (pathname && strcmp(pathname, "/dev/tty") == 0) return dup(0);

    char buf[1024];
    const char *p = rewrite_path(pathname, buf, sizeof(buf));
    mode_t mode = 0;
    if (flags & O_CREAT) {
        va_list ap;
        va_start(ap, flags);
        mode = (mode_t)va_arg(ap, int);
        va_end(ap);
    }
    int fd = real_openat(dirfd, p, flags, mode);
    if (fd < 0 && errno == EACCES) {
        dprintf(2, "[EACCES] openat: %s\n", p ? p : "(null)");
        errno = EACCES;
    }
    return fd;
}
