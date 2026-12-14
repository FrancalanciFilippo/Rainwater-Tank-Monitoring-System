#ifndef SERVODOOR_H
#define SERVODOOR_H

#include <Arduino.h>
#include <Servo.h>

class ServoDoor {
    public:
        ServoDoor(int pin);
        void init();
        void setAngle(int percent);
        int getAngle();
    private:
        Servo servo;
        int pin;
};

#endif