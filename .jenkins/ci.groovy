@Library('add-ons-shared-libs@develop') _

node {
    continuousIntegrationPipeline(
        buildType: "deploy",
        // no Debian packages (and no distrib module) to upload
        pushArtifacts: false,
        sonar: [
            enable: false
        ],
    )
}
