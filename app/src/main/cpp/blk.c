#include <jni.h>
#include <fcntl.h>
#include <unistd.h>
#include <sys/ioctl.h>
#include <stdio.h>

#define BLKGETSIZE  0x1260
#define BLKFLSBUF   0x1261

long blk_size(const char *dev)
{
    int fd = open(dev, O_RDONLY);
    if (fd < 0) return -1;
    unsigned long sectors = 0;
    long r = ioctl(fd, BLKGETSIZE, &sectors);
    close(fd);
    return r == 0 ? (long)sectors * 512L : -1;
}

int blk_write_verify(const char *dev, long off, int val)
{
    int fd = open(dev, O_RDWR | O_SYNC);
    if (fd < 0) return -1;
    unsigned char b = (unsigned char)val, rb = 0xFF;
    if (pwrite(fd, &b, 1, off) != 1)      { close(fd); return -2; }
    fsync(fd);
    ioctl(fd, BLKFLSBUF, 0);              /* drop the block cache, re-read NAND */
    if (pread(fd, &rb, 1, off) != 1)      { close(fd); return -3; }
    close(fd);
    return rb;
}
