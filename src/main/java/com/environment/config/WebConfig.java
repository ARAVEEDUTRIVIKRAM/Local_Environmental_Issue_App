package com.environment.config;

import org.springframework.context.annotation.Configuration;

/** Uploaded files are served only by FileController, not by a raw public directory mapping. */
@Configuration
public class WebConfig {}
