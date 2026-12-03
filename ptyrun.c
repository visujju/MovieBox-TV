#include <fcntl.h>
#include <poll.h>
#include <stdlib.h>
#include <sys/ioctl.h>
#include <sys/wait.h>
#include <termios.h>
#include <unistd.h>

int main(int argc, char **argv) {
    if (argc < 2) return 1;
    int master = posix_openpt(O_RDWR | O_NOCTTY);
    if (master < 0) return 2;
    if (grantpt(master) < 0 || unlockpt(master) < 0) return 3;
    char *slave_name = ptsname(master);
    if (!slave_name) return 4;

    struct winsize ws = { 28, 90, 0, 0 };
    ioctl(master, TIOCSWINSZ, &ws);

    pid_t pid = fork();
    if (pid == 0) {
        setsid();
        int slave = open(slave_name, O_RDWR);
        if (slave < 0) _exit(5);
        ioctl(slave, TIOCSCTTY, 0);
        dup2(slave, 0);
        dup2(slave, 1);
        dup2(slave, 2);
        if (slave > 2) close(slave);
        close(master);
        execv(argv[1], &argv[1]);
        _exit(127);
    }

    struct pollfd fds[2] = { { 0, POLLIN, 0 }, { master, POLLIN, 0 } };
    char buf[4096];
    while (poll(fds, 2, -1) > 0) {
        if (fds[0].revents & POLLIN) {
            ssize_t n = read(0, buf, sizeof(buf));
            if (n <= 0) break;
            write(master, buf, n);
        }
        if (fds[1].revents & POLLIN) {
            ssize_t n = read(master, buf, sizeof(buf));
            if (n <= 0) break;
            write(1, buf, n);
        }
        if (fds[1].revents & (POLLHUP | POLLERR)) break;
    }
    waitpid(pid, NULL, 0);
    return 0;
}
