# Kubernetes CI/CD 课程设计网站

这个项目实现了一个课程设计级别的 CI/CD 平台：用户注册登录后上传代码 ZIP 包，系统自动解压、构建 Docker 镜像、推送镜像仓库，并通过 Kubernetes 创建 Deployment 和 NodePort Service。

## 功能

- 用户注册、登录，使用 BCrypt 保存密码，登录后返回 JWT。
- 登录用户上传 `.zip` 代码包，文件大小上限 50MB。
- 后台异步执行 `docker build`、可选 `docker push`、`kubectl apply`。
- 每个部署任务生成独立镜像标签和 Kubernetes 资源名。
- 页面展示任务状态、构建日志、部署日志和访问地址。

## 本地运行

需要安装 Java 21、Maven、Docker、kubectl。

```bash
docker compose up -d mysql registry
mvn spring-boot:run
```

默认会使用 H2 文件数据库。若要使用 MySQL：

```bash
set DB_URL=jdbc:mysql://localhost:3306/course_cicd?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
set DB_USERNAME=course
set DB_PASSWORD=course123
set DB_DRIVER=com.mysql.cj.jdbc.Driver
mvn spring-boot:run
```

打开 `http://localhost:8080` 访问网站。

## 关键配置

通过环境变量调整：

- `IMAGE_REGISTRY`：镜像仓库地址，默认 `registry.local:5000`
- `IMAGE_PREFIX`：用户代码镜像前缀，默认 `course-app`
- `PUSH_IMAGE`：是否执行 `docker push`，默认 `true`
- `K8S_NAMESPACE`：部署命名空间，默认 `default`
- `NODE_IP`：生成访问地址时使用的节点 IP，默认 `localhost`
- `CONTAINER_PORT`：用户应用容器端口，默认 `8080`
- `UPLOAD_ROOT`：上传解压目录，默认 `./workspace/uploads`

示例静态应用在 `examples/sample-app`。演示时把该目录压缩成 ZIP 后上传。

## Kubernetes 平台部署

构建平台镜像：

```bash
mvn package
docker build -t registry.local:5000/course-cicd:latest .
docker push registry.local:5000/course-cicd:latest
kubectl apply -f k8s/platform.yaml
```

访问平台：

```bash
http://localhost:30080
```

## 验收演示

1. 启动 MySQL、Registry、网站。
2. 注册并登录用户。
3. 上传包含 `Dockerfile` 的 ZIP 包。
4. 在任务详情查看构建日志和部署日志。
5. 执行 `kubectl get deploy,svc` 查看生成的 Kubernetes 资源。
6. 点击页面中的访问地址打开部署后的应用。
