package com.codigo.booking.config;

import com.codigo.booking.scheduler.ClassEndJob;
import com.codigo.booking.scheduler.PackageExpiryJob;
import org.quartz.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuartzConfig {


    @Bean
    public JobDetail classEndJobDetail() {
        return JobBuilder.newJob(ClassEndJob.class)
                .withIdentity("classEndJob", "booking-jobs")
                .withDescription("Marks completed classes and refunds waitlisted credits")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger classEndTrigger(JobDetail classEndJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(classEndJobDetail)
                .withIdentity("classEndTrigger", "booking-triggers")
                .withDescription("Trigger for class end job - every minute")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 * * * * ?"))
                .build();
    }

//      job to expire user packages that have passed their expiry date.
//      runs every hour.
    @Bean
    public JobDetail packageExpiryJobDetail() {
        return JobBuilder.newJob(PackageExpiryJob.class)
                .withIdentity("packageExpiryJob", "booking-jobs")
                .withDescription("Expires user packages past their expiry date")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger packageExpiryTrigger(JobDetail packageExpiryJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(packageExpiryJobDetail)
                .withIdentity("packageExpiryTrigger", "booking-triggers")
                .withDescription("Trigger for package expiry job - every hour")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 0 * * * ?"))
                .build();
    }
}
