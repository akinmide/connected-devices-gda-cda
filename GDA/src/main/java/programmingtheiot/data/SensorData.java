/* Part of the Programming the Internet of Things project; see repository LICENSE. */
package programmingtheiot.data;

import java.io.Serializable;
import programmingtheiot.common.ConfigConst;

/** Carries a numeric sensor value with the common IoT message metadata. */
public class SensorData extends BaseIotData implements Serializable
{
    private static final long serialVersionUID = 1L;
    private float value;

    /** Initialize a sensor message with base-class defaults and zero value. */
    public SensorData()
    {
        super();
    }

    /** Initialize a sensor message with the specified sensor type identifier. */
    public SensorData(int sensorType)
    {
        super();
        setTypeID(sensorType);
    }

    /** Return the numeric reading received from the sensor or JSON payload. */
    public float getValue()
    {
        return this.value;
    }

    /** Store the numeric sensor reading. */
    public void setValue(float val)
    {
        this.value = val;
    }

    /** Return common metadata followed by the sensor value for logging. */
    @Override
    public String toString()
    {
        return super.toString() + "," + ConfigConst.VALUE_PROP + "=" + this.value;
    }

    /** Copy a value only from another sensor message. */
    @Override
    protected void handleUpdateData(BaseIotData data)
    {
        if (data instanceof SensorData) {
            this.value = ((SensorData) data).getValue();
        }
    }
}
