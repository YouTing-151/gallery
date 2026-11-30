package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.RewardQuery;
import com.gallery.gallerybackend.dto.RewardRequest;
import com.gallery.gallerybackend.dto.RewardVO;
import com.gallery.gallerybackend.entity.Reward;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.mapper.RewardMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.RewardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 打赏实现：单博主站点，被打赏对象由服务端按角色解析，防前端伪造
 */
@Service
public class RewardServiceImpl implements RewardService {

    private final RewardMapper rewardMapper;
    private final UserMapper userMapper;

    public RewardServiceImpl(RewardMapper rewardMapper, UserMapper userMapper) {
        this.rewardMapper = rewardMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public Long create(RewardRequest request) {
        Long userId = SecurityUtils.currentUserId();
        User blogger = userMapper.selectByRole("blogger");
        if (blogger == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "站点博主账号不存在，暂不能打赏");
        }
        if (blogger.getId().equals(userId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不能给自己打赏");
        }
        if (request.getAmount().scale() > 2) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "金额最多保留两位小数");
        }
        Reward reward = new Reward();
        reward.setUserId(userId);
        reward.setBloggerId(blogger.getId());
        reward.setAmount(request.getAmount());
        rewardMapper.insert(reward);
        return reward.getId();
    }

    @Override
    public PageResult<RewardVO> page(RewardQuery query) {
        Long userId = null;
        Long bloggerId = null;
        LoginUser current = SecurityUtils.currentUser();
        List<String> roles = current.getRoles();
        boolean isStaff = roles != null && roles.contains("admin");
        boolean isBlogger = roles != null && roles.contains("blogger");
        if (isBlogger) {
            // 博主看自己收到的打赏
            bloggerId = current.getUserId();
        } else if (!isStaff) {
            // 普通用户看自己打赏出去的
            userId = current.getUserId();
        }
        List<Reward> rewards = rewardMapper.selectPage(userId, bloggerId, query.getOffset(), query.getSize());
        int total = rewardMapper.countPage(userId, bloggerId);
        List<RewardVO> list = new ArrayList<>();
        for (Reward reward : rewards) {
            list.add(toVO(reward));
        }
        return PageResult.of(list, total, query.getPage(), query.getSize());
    }

    @Override
    public BigDecimal totalAmount() {
        User blogger = userMapper.selectByRole("blogger");
        if (blogger == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = rewardMapper.sumAmountByBlogger(blogger.getId());
        return sum == null ? BigDecimal.ZERO : sum;
    }

    private RewardVO toVO(Reward reward) {
        RewardVO vo = new RewardVO();
        vo.setId(reward.getId());
        vo.setUserId(reward.getUserId());
        vo.setAmount(reward.getAmount());
        vo.setCreateTime(reward.getCreateTime());
        User user = userMapper.selectById(reward.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname());
        }
        return vo;
    }
}