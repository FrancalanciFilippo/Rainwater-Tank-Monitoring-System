#include "ServoDoor.h"

ServoDoor::ServoDoor(int pin) {
    this->pin = pin;
}

void ServoDoor::init() {
    servo.attach(pin);
    setAngle(0);
}

void ServoDoor::setAngle(int percent) {
    int angle = map(percent, 0, 100, 0, 180);
    servo.write(angle);
}

int ServoDoor::getAngle() {
    return servo.read();
}