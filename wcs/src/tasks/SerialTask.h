#ifndef SERIAL_TASK_H
#define SERIAL_TASK_H

#include "Task.h"
#include "Serial/MsgService.h"
#include "../sharedData.h"

extern State currentState;

enum AutomaticCommand {
    OPEN,
    CLOSE,
    HALF_OPEN
};

class SerialTask : public Task
{
public:
    SerialTask();
    void init(int period);
    void tick();
};

#endif
